package com.kajerbazar.app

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
}
