package com.moyun.weather.dlam.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.moyun.weather.dlam.data.model.GeoPoint
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

object LocationHelper {

    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    /** 最近一次已知纬度（无定位权限/无缓存返回 null），供穿搭季节判定使用。 */
    @SuppressLint("MissingPermission")
    fun lastLatitude(context: Context): Double? = lastPoint(context)?.lat

    /** 最近一次已知坐标（纬度/经度），用于日出日落与观景时机推算。 */
    @SuppressLint("MissingPermission")
    fun lastPoint(context: Context): GeoPoint? {
        if (!hasPermission(context)) return null
        return runCatching {
            lastKnown(context)?.let { GeoPoint(it.latitude, it.longitude) }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): GeoPoint? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = buildList {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
            if (lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) add(LocationManager.PASSIVE_PROVIDER)
        }
        if (providers.isEmpty()) return lastKnown(context)?.let { reverseGeocode(context, it) }

        // 先尝试单次精确定位
        val fresh = requestCurrent(lm, providers.first(), context)
            ?: providers.drop(1).mapNotNull { requestCurrent(lm, it, context) }
                .maxByOrNull { it.accuracy }
        val loc = fresh ?: lastKnown(context) ?: return null
        return reverseGeocode(context, loc)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrent(
        lm: LocationManager,
        provider: String,
        context: Context
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                    if (cont.isActive) cont.resume(location)
                }
            } catch (e: SecurityException) {
                if (cont.isActive) cont.resume(null)
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, object : android.location.LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                    }

                    override fun onProviderDisabled(p: String) {}
                    override fun onProviderEnabled(p: String) {}
                }, context.mainLooper)
            } catch (e: SecurityException) {
                if (cont.isActive) cont.resume(null)
            }
            cont.invokeOnCancellation { }
        }
        // 超时保护
        android.os.Handler(context.mainLooper).postDelayed({
            if (cont.isActive) cont.resume(null)
        }, 9000)
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
        } catch (e: SecurityException) {
            null
        }
    }

    private fun reverseGeocode(context: Context, loc: Location): GeoPoint {
        var city = ""
        var district = ""
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Geocoder(context, Locale.CHINA).getFromLocation(
                    loc.latitude, loc.longitude, 1
                ) { addresses ->
                    val a = addresses.firstOrNull()
                    if (a != null) {
                        city = a.locality ?: a.subAdminArea ?: a.adminArea.orEmpty()
                        district = a.subLocality ?: a.locality.orEmpty()
                    }
                }
                // 异步回调，短暂等待系统地理编码
                Thread.sleep(1200)
            } else {
                @Suppress("DEPRECATION")
                val list = Geocoder(context, Locale.CHINA)
                    .getFromLocation(loc.latitude, loc.longitude, 1)
                val a = list?.firstOrNull()
                if (a != null) {
                    city = a.locality ?: a.subAdminArea ?: a.adminArea ?: ""
                    district = a.subLocality ?: a.locality ?: ""
                }
            }
        } catch (e: Exception) {
            // 无 Google 服务时地理编码会失败，忽略
        }
        return GeoPoint(
            lat = loc.latitude,
            lng = loc.longitude,
            city = city.orEmpty(),
            district = district.orEmpty()
        )
    }
}
