package com.moyun.weather.dlam

import android.os.Build
import androidx.test.core.app.ActivityScenario
import com.moyun.weather.dlam.ui.onboarding.OnboardingActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], application = MoyunApp::class)
class OnboardingStep2Test {

    @Test
    fun gotoStep2_doesNotCrash() {
        val scenario = ActivityScenario.launch(OnboardingActivity::class.java)
        scenario.onActivity { activity ->
            val m = OnboardingActivity::class.java.getDeclaredMethod("gotoStep", Int::class.javaPrimitiveType)
            m.isAccessible = true
            m.invoke(activity, 2)
        }
        scenario.close()
    }
}
