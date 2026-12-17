package com.arshfaris.xflox

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.arshfaris.xflox.config.AppConfig
import com.arshfaris.xflox.model.CameraFilterPreset
import com.arshfaris.xflox.model.CaptureDestination
import com.arshfaris.xflox.model.FeedPost
import com.arshfaris.xflox.model.IntruderEvent
import com.arshfaris.xflox.model.SecurityQuestionRecord
import com.arshfaris.xflox.security.ChatVaultStore
import com.arshfaris.xflox.security.VaultCryptoHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
        assertEquals("Xflox", appName)
    }

    @Test
    fun authScreenIsCleanProductionWithNoLivePreviewButton() {
        composeRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tab_login")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("tab_create_account")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("email_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("password_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("email_auth_submit_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("live_preview_button").assertDoesNotExist()
        composeRule.onNodeWithText("Enter App (Live Preview Mode)").assertDoesNotExist()

        composeRule.onNodeWithTag("tab_create_account").performClick()
        composeRule.onNodeWithTag("full_name_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("username_input")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun appConfigRetainsKeysAndAdminEmailOutsideUi() {
        assertEquals("arshfaris23@gmail.com", AppConfig.ADMIN_EMAIL)
        assertTrue(AppConfig.isAdminEmail("arshfaris23@gmail.com"))
        assertFalse(AppConfig.isAdminEmail("regular@gmail.com"))
        assertTrue(AppConfig.ADMOB_APP_ID.isNotBlank())
        assertTrue(AppConfig.UNITY_GAME_ID.isNotBlank())
        assertTrue(AppConfig.STARTIO_APP_ID.isNotBlank())
    }

    @Test
    fun vaultCryptoHashesPinVoiceAndCustomSecurityQuestions() {
        val (pinSalt, pinHash) = VaultCryptoHelper.hashSecret(VaultCryptoHelper.normalizePin("2580"))
        assertNotEquals("2580", pinHash)
        assertTrue(VaultCryptoHelper.verifySecret(VaultCryptoHelper.normalizePin("2580"), pinSalt, pinHash))
        assertFalse(VaultCryptoHelper.verifySecret(VaultCryptoHelper.normalizePin("1111"), pinSalt, pinHash))

        val (voiceSalt, voiceHash) = VaultCryptoHelper.hashSecret(
            VaultCryptoHelper.normalizeVoicePhrase("Open My Xflox Vault!")
        )
        assertTrue(
            VaultCryptoHelper.verifySecret(
                VaultCryptoHelper.normalizeVoicePhrase("open my xflox vault"),
                voiceSalt,
                voiceHash
            )
        )
        assertFalse(
            VaultCryptoHelper.verifySecret(
                VaultCryptoHelper.normalizeVoicePhrase("wrong phrase"),
                voiceSalt,
                voiceHash
            )
        )

        val (ansSalt, ansHash) = VaultCryptoHelper.hashSecret(
            VaultCryptoHelper.normalizeSecurityAnswer("  Delhi Public School ")
        )
        assertTrue(
            VaultCryptoHelper.verifySecret(
                VaultCryptoHelper.normalizeSecurityAnswer("delhi  public school"),
                ansSalt,
                ansHash
            )
        )
    }

    @Test
    fun chatVaultStorePersistsEncryptedVaultQuestionsAndIntruderEvents() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = ChatVaultStore(context)
        val uid = "vault_test_user_1"
        val (pinSalt, pinHash) = VaultCryptoHelper.hashSecret("4321")
        val (qSalt, qHash) = VaultCryptoHelper.hashSecret("mango")

        store.updateVault(uid) {
            it.copy(
                isConfigured = true,
                pinSalt = pinSalt,
                pinHash = pinHash,
                biometricEnabled = true,
                intruderSelfieEnabled = true,
                lockedPeerUids = setOf("peer_abc"),
                securityQuestions = listOf(
                    SecurityQuestionRecord(
                        id = "custom_1",
                        question = "What is your favorite fruit?",
                        salt = qSalt,
                        answerHash = qHash
                    )
                ),
                failedAttempts = 2,
                intruderEvents = listOf(
                    IntruderEvent(
                        id = "ev_1",
                        timestamp = 1700000000L,
                        attemptCount = 2,
                        savedUri = "content://media/external/images/media/99",
                        savedLocationLabel = "Pictures/Xflox_Security/XFLOX_SECURITY_1.jpg",
                        targetPeerUid = "peer_abc"
                    )
                ),
                hasUnseenIntruderAlert = true
            )
        }

        val loaded = store.observeVault(uid).first()
        assertTrue(loaded.isConfigured)
        assertEquals(setOf("peer_abc"), loaded.lockedPeerUids)
        assertEquals(1, loaded.securityQuestions.size)
        assertEquals("What is your favorite fruit?", loaded.securityQuestions.first().question)
        assertEquals(2, loaded.failedAttempts)
        assertTrue(loaded.hasUnseenIntruderAlert)
        assertEquals(1, loaded.intruderEvents.size)
        assertTrue(VaultCryptoHelper.verifySecret("4321", loaded.pinSalt, loaded.pinHash))
        assertTrue(VaultCryptoHelper.verifySecret("mango", loaded.securityQuestions.first().salt, loaded.securityQuestions.first().answerHash))
    }

    @Test
    fun cameraFilterPresetsAndFeedPostModelCoverAllStudioFilters() {
        val names = CameraFilterPreset.entries.map { it.displayName }
        assertTrue(names.contains("Original"))
        assertTrue(names.contains("Neon Cyber"))
        assertTrue(names.contains("Golden Hour"))
        assertTrue(names.contains("Noir B&W"))
        assertTrue(names.contains("Vivid Pop"))
        assertTrue(names.contains("Dreamy Glow"))
        assertTrue(names.contains("Vintage Film"))
        assertTrue(names.contains("Cool Aqua"))
        assertTrue(names.contains("Sunset Rose"))
        assertEquals(9, CameraFilterPreset.entries.size)

        CameraFilterPreset.entries.forEach { preset ->
            assertEquals(20, preset.matrixValues.size)
            assertEquals(preset, CameraFilterPreset.fromName(preset.displayName))
        }
        assertEquals(CameraFilterPreset.ORIGINAL, CameraFilterPreset.fromName("unknown_filter"))
        assertEquals(3, CaptureDestination.entries.size)

        val post = FeedPost(
            id = "p1",
            authorUid = "u1",
            mediaUrl = "https://example.com/photo.jpg",
            filterName = "Neon Cyber"
        )
        assertEquals("Neon Cyber", post.filterName)
        assertFalse(post.isVideo)
    }
}
