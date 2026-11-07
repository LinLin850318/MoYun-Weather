package com.moyun.weather.dlam.render

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.SystemClock
import android.util.Log
import com.moyun.weather.dlam.engine.NativeHyperEngine
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * 晨曦主题原生渲染视图：GLSurfaceView + 自研 libhyper_opengl.so。
 * 若原生库缺失或着色器创建失败，回调 [onUnavailable]，宿主切换到 Canvas 引擎。
 */
class NativeWeatherSurfaceView(context: Context) : GLSurfaceView(context) {

    companion object { private const val TAG = "NativeWeatherSurface" }

    @Volatile var available = false
        private set
    var onUnavailable: (() -> Unit)? = null
    var onReady: (() -> Unit)? = null

    private var handle = 0L
    private var condition = 1
    private var dayPart = 2
    private var intensity = 0.5f
    private var wind = 0.3f
    private var windDirection = 0.0f

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(object : Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                if (!NativeHyperEngine.ensureLoaded()) {
                    Log.w(TAG, "native lib unavailable")
                    notifyUnavailable()
                    return
                }
                handle = runCatching { NativeHyperEngine.nativeCreate() }.getOrDefault(0L)
                if (handle == 0L) { notifyUnavailable(); return }
                available = runCatching { NativeHyperEngine.nativeSurfaceCreated(handle) }
                    .getOrDefault(false)
                if (!available) {
                    Log.w(TAG, "native surface init failed")
                    notifyUnavailable()
                } else {
                    Log.i(TAG, "native engine ready")
                    post { onReady?.invoke() }
                }
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                if (handle != 0L) {
                    NativeHyperEngine.nativeSurfaceChanged(
                        handle, width, height, resources.displayMetrics.density)
                }
            }

            override fun onDrawFrame(gl: GL10?) {
                if (handle != 0L) {
                    NativeHyperEngine.nativeDrawFrame(handle, SystemClock.elapsedRealtime())
                }
            }
        })
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun pushWeather(conditionIndex: Int, dayPartIndex: Int, intensity: Float) {
        condition = conditionIndex
        dayPart = dayPartIndex
        this.intensity = intensity
        if (handle != 0L) {
            queueEvent {
                NativeHyperEngine.nativeSetWeather(
                    handle, condition, dayPart, intensity, wind, windDirection)
            }
        }
    }

    fun setSpeedMultiplier(multiplier: Float) {
        if (handle != 0L) queueEvent { NativeHyperEngine.nativeSetSpeed(handle, multiplier) }
    }

    fun release() {
        if (handle != 0L) {
            NativeHyperEngine.nativeDestroy(handle)
            handle = 0L
        }
    }

    private fun notifyUnavailable() {
        available = false
        post { onUnavailable?.invoke() }
    }
}
