package com.moyun.weather.dlam.util

import android.app.Activity
import android.app.Application
import android.os.Bundle

/**
 * Activity 生命周期日志记录器（移植自 xin-liu-notebook）
 */
class ActivityLifecycleLogger : Application.ActivityLifecycleCallbacks {

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onCreate")
    }

    override fun onActivityStarted(activity: Activity) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onStart")
    }

    override fun onActivityResumed(activity: Activity) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onResume")
    }

    override fun onActivityPaused(activity: Activity) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onPause")
    }

    override fun onActivityStopped(activity: Activity) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onStop")
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onSaveInstanceState")
    }

    override fun onActivityDestroyed(activity: Activity) {
        AppLogger.logActivityEvent(activity.javaClass.simpleName, "onDestroy")
    }
}
