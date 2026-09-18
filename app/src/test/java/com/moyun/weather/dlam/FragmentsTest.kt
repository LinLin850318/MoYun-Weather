package com.moyun.weather.dlam

import android.os.Build
import androidx.test.core.app.ActivityScenario
import com.moyun.weather.dlam.ui.about.AboutFragment
import com.moyun.weather.dlam.ui.features.FeaturesFragment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], application = MoyunApp::class)
class FragmentsTest {

    private fun hostFragment(factory: () -> androidx.fragment.app.Fragment) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            val frag = factory()
            activity.supportFragmentManager.beginTransaction()
                .replace(R.id.container, frag)
                .commitNow()
            // 触发 content.post { build() }
            shadowOf(android.os.Looper.getMainLooper()).idle()
        }
        scenario.close()
    }

    @Test
    fun featuresFragment_doesNotCrash() = hostFragment { FeaturesFragment() }

    @Test
    fun aboutFragment_doesNotCrash() = hostFragment { AboutFragment() }
}
