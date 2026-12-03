package com.kajerbazar.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostComposerRulesTest {
    @Test fun allowsEverySupportedAudienceWhenContentExists() {
        listOf("public", "followers", "only_me").forEach { audience ->
            assertTrue(PostComposerRules.canPublish("কাজের খবর", false, false, audience))
            assertTrue(PostComposerRules.canPublish("", true, false, audience))
            assertTrue(PostComposerRules.canPublish("", false, true, audience))
        }
    }

    @Test fun requiresAnExplicitAudienceBeforePublishing() {
        assertFalse(PostComposerRules.canPublish("কাজের খবর", false, false, ""))
        assertFalse(PostComposerRules.canPublish("কাজের খবর", true, false, "friends"))
    }

    @Test fun requiresTextOrMedia() {
        assertFalse(PostComposerRules.canPublish("   ", false, false, "public"))
    }

    @Test fun rejectsCaptionLongerThanFiveHundredCharacters() {
        assertFalse(PostComposerRules.canPublish("ক".repeat(501), false, false, "public"))
        assertTrue(PostComposerRules.canPublish("ক".repeat(500), false, false, "public"))
    }

    @Test fun validatesKnownVideoSizeBeforeReadingFile() {
        val limit = 50L * 1024L * 1024L
        assertTrue(PostComposerRules.isVideoSizeAllowed(12L * 1024L * 1024L))
        assertTrue(PostComposerRules.isVideoSizeAllowed(limit))
        assertFalse(PostComposerRules.isVideoSizeAllowed(limit + 1L))
        assertFalse(PostComposerRules.isVideoSizeAllowed(0L))
        assertTrue(PostComposerRules.isVideoSizeAllowed(-1L))
    }

    @Test fun keepsOnlyUnuploadedVideosAfterPartialSuccess() {
        val videos = listOf("video-1", "video-2", "video-3")
        assertEquals(listOf("video-2", "video-3"),
            PostComposerRules.remainingAfterSuccessfulUploads(videos, 1))
        assertEquals(emptyList<String>(),
            PostComposerRules.remainingAfterSuccessfulUploads(videos, 3))
    }

    @Test fun clampsUploadedCountToValidRange() {
        val videos = listOf("video-1", "video-2")
        assertEquals(videos, PostComposerRules.remainingAfterSuccessfulUploads(videos, -1))
        assertEquals(emptyList<String>(),
            PostComposerRules.remainingAfterSuccessfulUploads(videos, 99))
    }
}
