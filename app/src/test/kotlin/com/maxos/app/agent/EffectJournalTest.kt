package com.maxos.app.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectJournalTest {
    @Test fun idempotentTrackingPreventsDuplicateSideEffectsWithinWindow() {
        var now = 1_000L
        var persisted: String? = null
        val journal = EffectJournal(
            load = { persisted },
            save = { persisted = it },
            clock = { now },
            windowMs = 60_000L
        )
        val key = EffectJournal.keyFor("send_sms", mapOf("to" to "Kim", "text" to "hi"))
        assertNull(journal.check(key))
        assertTrue(journal.begin(key, "send_sms"))
        assertFalse(journal.begin(key, "send_sms"))
        assertEquals(EffectStatus.PENDING, journal.check(key)?.status)

        journal.complete(key, "send_sms", EffectStatus.COMPLETED, "Sent SMS to Kim")
        assertEquals(EffectStatus.COMPLETED, journal.check(key)?.status)
        assertFalse(journal.begin(key, "send_sms"))

        // Reloading from persisted JSON preserves completed state within window.
        val reloaded = EffectJournal(load = { persisted }, save = { persisted = it }, clock = { now }, windowMs = 60_000L)
        assertNotNull(reloaded.check(key))

        // Failed actions can be retried; expired completed actions can run again after window.
        val failKey = EffectJournal.keyFor("email_send", mapOf("to" to "a@b.com"))
        assertTrue(reloaded.begin(failKey, "email_send"))
        reloaded.complete(failKey, "email_send", EffectStatus.FAILED, "Network error")
        assertNull(reloaded.check(failKey))
        assertTrue(reloaded.begin(failKey, "email_send"))

        now += 61_000L
        assertNull(reloaded.check(key))
        assertTrue(reloaded.begin(key, "send_sms"))
    }
}
