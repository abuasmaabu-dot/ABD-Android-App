package com.abdullah.abd

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Runs only in the clean CI emulator. Never creates a shop or posts a payment.
@RunWith(AndroidJUnit4::class)
class WorkspaceFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun find(label:String):SemanticsNodeInteraction {
        ui.waitUntil(15000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        return ui.onAllNodesWithText(label).onFirst()
    }
    @Test fun welcomeToReports() {
        ui.waitUntil(15000) { ui.onAllNodesWithText("Get Started").fetchSemanticsNodes().isNotEmpty() }
        find("Get Started").performScrollTo().performClick()
        find("Continue with Email").performScrollTo().performClick()
        find("Preview email access").performScrollTo().performClick()
        find("ACCESS PASS").assertExists()
        find("Continue").performScrollTo().performClick()
        find("Hi, Abdullah").assertIsDisplayed()
        find("GALAXY").assertIsDisplayed()
        find("Submit cash").assertExists()
        find("Import").assertExists()
        val pm = ui.activity.packageManager
        val launcher = android.content.ComponentName(ui.activity.packageName, "com.abdullah.abd.LauncherIcon7")
        check(pm.getActivityInfo(launcher,0).enabled)
        find("NET AMOUNT").performClick()
        find("COLLECTION BREAKDOWN · AED").assertExists()
        find("Shops").performClick()
        find("Shops & POS").assertIsDisplayed()
        find("Collect").performClick()
        find("Record collection").assertExists()
        ui.onNodeWithContentDescription("Close").performClick()
        ui.waitForIdle()
        find("Route").performClick()
        find("Smart Route").assertIsDisplayed()
        find("Reports").performClick()
        find("Reports & Analytics").assertIsDisplayed()
        ui.onNodeWithContentDescription("Switch theme").performClick()
        ui.onNodeWithContentDescription("Workspace").performClick()
        find("Collection history").assertExists()
        ui.onNodeWithContentDescription("QR Hub").performClick()
        find("Contact name").assertExists()
    }
}
