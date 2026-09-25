// Adapted from SideKey / Kyant Backdrop for ShizukuNext; modified namespace and compatibility.
package com.moyun.weather.dlam.liquid.tabs.utils

suspend fun awaitFrame() {
    kotlinx.coroutines.android.awaitFrame()
}
