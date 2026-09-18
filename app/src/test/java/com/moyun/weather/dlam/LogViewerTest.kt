package com.moyun.weather.dlam

import android.os.Build
import androidx.test.core.app.ActivityScenario
import com.moyun.weather.dlam.ui.log.LogViewerActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], application = MoyunApp::class)
class LogViewerTest {

    @Test
    fun logViewer_doesNotCrash() {
        val scenario = ActivityScenario.launch(LogViewerActivity::class.java)
        scenario.close()
    }
}
