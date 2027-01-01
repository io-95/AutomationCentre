package io.github.io95.automationcentre.ui

import androidx.test.core.app.ApplicationProvider
import io.github.io95.automationcentre.AutomationCentreApp
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/** Lets a test start on the landing screen. Needs a lower order than the rule that starts the activity. */
class OnboardingDone : ExternalResource() {
    override fun before() = runBlocking {
        ApplicationProvider.getApplicationContext<AutomationCentreApp>().settings.setOnboardingDone()
    }
}
