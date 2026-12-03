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

    fun isVideoSizeAllowed(sizeBytes: Long, maxBytes: Long = 50L * 1024L * 1024L): Boolean =
        sizeBytes < 0L || sizeBytes in 1L..maxBytes

    fun <T> remainingAfterSuccessfulUploads(items: List<T>, uploadedCount: Int): List<T> =
        items.drop(uploadedCount.coerceIn(0, items.size))
}
