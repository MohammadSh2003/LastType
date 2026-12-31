package com.example

import com.example.data.preferences.UserSettings
import com.example.data.repository.DraftRepository
import com.example.service.CaptureSessionController
import com.example.service.GlobalCaptureStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureSessionControllerTest {

    private class TestHarness(
        private val scope: CoroutineScope,
        private val cipher: FakePrefixCipher = FakePrefixCipher(shouldFail = false),
        private val onBeforeSave: (suspend () -> Unit)? = null,
    ) {
        val dao = FakeDraftDao()
        val repository = DraftRepository(dao, cipher)
        var nowMs = 1_000L
        var memorySnapshot = ""
        var latestStatus = GlobalCaptureStatus()
        var notifClearedForSensitiveCount = 0
        var lastNotifCanCopy = false
        var lastNotifLength = 0

        val controller = CaptureSessionController(
            scope = scope,
            flushDispatcher = Dispatchers.Unconfined,
            saveDraft = { id, content, pkg, label ->
                onBeforeSave?.invoke()
                repository.saveExternalCapturedDraft(id, content, pkg, label)
            },
            deleteDraft = { id -> repository.deleteDraft(id) },
            onMemorySnapshotChanged = { text, _ -> memorySnapshot = text },
            onStatusUpdated = { st -> latestStatus = st },
            onNotificationSync = { _, st, _ ->
                lastNotifCanCopy = memorySnapshot.isNotBlank()
                lastNotifLength = st.lastCapturedLength
            },
            onNotificationClearForSensitive = {
                notifClearedForSensitiveCount++
                lastNotifCanCopy = false
                lastNotifLength = 0
            },
            clock = { nowMs },
        )

        fun type(text: String, sensitiveMeta: Boolean = false, viewId: String = "et_input") {
            controller.onTextEvent(
                sourcePkg = "com.example.msg",
                ownPackageName = "io.github.mohammadsh2003.lasttype",
                appLabel = "Messenger",
                windowId = 7,
                viewId = viewId,
                capturedText = text,
                isSensitiveMetadata = sensitiveMeta,
                settings = UserSettings(statusNotificationEnabled = true),
            )
        }
    }

    @Test
    fun `step by step card typing deletes saved partial draft, memory snapshot, and notification`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher))

        // Step 1: user types first 4 digits and pauses -> partial draft gets persisted
        harness.type("6037")
        harness.nowMs += 500L
        testScheduler.advanceTimeBy(450L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)
        assertEquals("6037", harness.memorySnapshot)
        assertTrue(harness.lastNotifCanCopy)

        // Step 2: user types 8 digits and pauses -> same draft updated
        harness.type("6037 9971")
        harness.nowMs += 500L
        testScheduler.advanceTimeBy(450L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)
        assertEquals("6037 9971", harness.repository.allDrafts.first().single().content)

        // Step 3: user types 12 digits and pauses -> same draft updated
        harness.type("6037 9971 1234")
        harness.nowMs += 500L
        testScheduler.advanceTimeBy(450L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)

        // Step 4: user completes valid Luhn 16-digit card number
        harness.type("6037 9971 1234 5674")
        testScheduler.advanceTimeBy(2_000L)
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue("Partial card draft must be deleted from DB", harness.dao.rawRows().isEmpty())
        assertEquals("Memory snapshot must be wiped", "", harness.memorySnapshot)
        assertEquals(0, harness.latestStatus.lastCapturedLength)
        assertFalse("Notification copy action must be cleared", harness.lastNotifCanCopy)
        assertTrue(harness.notifClearedForSensitiveCount > 0)
    }

    @Test
    fun `step by step persian digit card typing wipes partial draft and notification`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher))

        harness.type("۶۰۳۷ ۹۹۷۱")
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)

        harness.type("۶۰۳۷ ۹۹۷۱ ۱۲۳۴ ۵۶۷۴")
        testScheduler.advanceTimeBy(2_000L)
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue(harness.dao.rawRows().isEmpty())
        assertEquals("", harness.memorySnapshot)
        assertFalse(harness.lastNotifCanCopy)
    }

    @Test
    fun `pending unsaved edit is cancelled when sensitive card number arrives before debounce`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher))

        harness.type("6037 9971 1234")
        harness.nowMs += 100L
        testScheduler.advanceTimeBy(100L)
        harness.type("6037 9971 1234 5674")
        testScheduler.advanceTimeBy(2_000L)
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue(harness.dao.rawRows().isEmpty())
        assertEquals("", harness.memorySnapshot)
        assertFalse(harness.lastNotifCanCopy)
    }

    @Test
    fun `sensitive metadata after partial capture wipes previous partial draft`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher))

        harness.type("1234")
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)

        harness.type("12345", sensitiveMeta = true)
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue(harness.dao.rawRows().isEmpty())
        assertEquals("", harness.memorySnapshot)
        assertEquals(0, harness.latestStatus.lastCapturedLength)
        assertFalse(harness.lastNotifCanCopy)
    }

    @Test
    fun `step by step seed phrase typing deletes partial 11 word draft on 12th word`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher))

        val elevenWords = "apple brave cloud delta eagle frost grape honey index jewel kite"
        harness.type(elevenWords)
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        assertEquals(1, harness.dao.rawRows().size)

        harness.type("$elevenWords lemon")
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue(harness.dao.rawRows().isEmpty())
        assertEquals("", harness.memorySnapshot)
        assertFalse(harness.lastNotifCanCopy)
    }

    @Test
    fun `flushBeforeDestroy saves last pending draft even when scope is immediately cancelled`() = runTest {
        val serviceScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val harness = TestHarness(serviceScope)

        val finalMessage = "آخرین جمله قبل از بسته شدن سرویس"
        harness.type(finalMessage)
        // Pending save has NOT fired yet (still inside 400ms debounce window)
        assertTrue(harness.dao.rawRows().isEmpty())

        // Simulate onDestroy sequence: flushBeforeDestroy() THEN serviceScope.cancel()
        harness.controller.flushBeforeDestroy()
        serviceScope.cancel()

        assertEquals(1, harness.dao.rawRows().size)
        val saved = harness.repository.allDrafts.first().single()
        assertEquals(finalMessage, saved.content)
    }

    @Test
    fun `in flight partial save completed after sensitive detection is immediately deleted`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val harness = TestHarness(scope, onBeforeSave = { gate.await() })

        // Start a save that stalls mid-flight by switching sessions after partial typing
        harness.type("6037 9971 1234", viewId = "et_card")
        harness.controller.flushPendingAsync() // blocked on gate inside saveDraft

        // While partial save is still in-flight, user completes valid Luhn card number
        harness.type("6037 9971 1234 5674", viewId = "et_card")

        // Now let the in-flight partial save finish
        gate.complete(Unit)
        harness.controller.awaitIdle()

        assertTrue("In-flight partial draft must be deleted once it completes", harness.dao.rawRows().isEmpty())
        assertEquals("", harness.memorySnapshot)
        assertFalse(harness.lastNotifCanCopy)
        scope.cancel()
    }

    @Test
    fun `encryption failure during capture does not store plaintext and exposes error`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val harness = TestHarness(TestScope(dispatcher), cipher = FakePrefixCipher(shouldFail = true))

        harness.type("این متن نباید خام ذخیره شود")
        testScheduler.advanceTimeBy(500L)
        testScheduler.runCurrent()
        harness.controller.awaitIdle()

        assertTrue(harness.dao.rawRows().isEmpty())
        assertNotNull(harness.repository.encryptionError.value)
    }
}
