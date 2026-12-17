package ru.orbita.shared

import android.app.Activity
import android.app.Application
import android.os.Bundle

object OrbitaAndroid {
    lateinit var appContext: android.content.Context
        private set
    var currentActivity: Activity? = null
        private set

    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        val app = appContext as? Application
        app?.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                currentActivity = activity
            }
            override fun onActivityStarted(activity: Activity) { currentActivity = activity }
            override fun onActivityResumed(activity: Activity) { currentActivity = activity }
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {
                if (currentActivity === activity) currentActivity = null
            }
        })
    }
}
