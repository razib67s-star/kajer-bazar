package com.kajerbazar.app

/**
 * Pure validation rules for the post composer. Kept separate so audience and
 * publish-button behaviour can be covered by fast JVM unit tests.
 */
object PostComposerRules {
    private val allowedVisibilities = setOf("public", "followers", "only_me")

    fun canPublish(
        caption: String,
        hasImages: Boolean,
        hasVideos: Boolean,
        visibility: String
    ): Boolean {
        val hasContent = caption.trim().isNotEmpty() || hasImages || hasVideos
        return visibility in allowedVisibilities && hasContent && caption.length <= 500
    }
}
