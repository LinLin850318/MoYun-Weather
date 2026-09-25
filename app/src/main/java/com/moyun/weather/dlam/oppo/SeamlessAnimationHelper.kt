package com.moyun.weather.dlam.oppo

import android.app.Activity
import android.os.Build
import android.util.Log
import android.view.View

/**
 * OPPO无缝动画(Seamless Animation)助手
 * 提供Activity转场共享元素动画
 */
object SeamlessAnimationHelper {

    private const val TAG = "SeamlessAnim"

    fun isSupported(): Boolean {
        return try {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (Build.MANUFACTURER.equals("OPPO", true) ||
                 Build.MANUFACTURER.equals("OnePlus", true) ||
                 Build.MANUFACTURER.equals("realme", true))
        } catch (e: Exception) { false }
    }

    fun setupSharedElement(activity: Activity, sharedElement: View, transitionName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                sharedElement.transitionName = transitionName
            }
        } catch (e: Exception) {
            Log.w(TAG, "setupSharedElement failed: ${e.message}")
        }
    }

    fun startActivityWithTransition(activity: Activity, intent: android.content.Intent, sharedElements: List<Pair<View, String>>) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && isSupported()) {
                val pairs = sharedElements.map { (view, name) ->
                    android.util.Pair(view, name)
                }.toTypedArray()
                val options = android.app.ActivityOptions.makeSceneTransitionAnimation(activity, *pairs)
                activity.startActivity(intent, options.toBundle())
            } else {
                activity.startActivity(intent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startActivityWithTransition failed: ${e.message}")
            activity.startActivity(intent)
        }
    }

    fun enableSeamlessTransition(activity: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                activity.window.requestFeature(android.view.Window.FEATURE_CONTENT_TRANSITIONS)
                activity.window.allowEnterTransitionOverlap = true
                activity.window.allowReturnTransitionOverlap = true
            }
        } catch (e: Exception) {
            Log.w(TAG, "enableSeamlessTransition failed: ${e.message}")
        }
    }
}
