package com.example.mezany

/**
 * Ephemeral duplicate detection for one photo QA lab session.
 * Fingerprints are NEVER persisted, exported, logged or sent anywhere.
 * Only samples successfully saved by the reviewer are marked as seen.
 * Cross-session and visually altered duplicates still need human review.
 */
internal class PhotoQaSessionDedup {
    private val acceptedFingerprints=mutableSetOf<String>()

    fun alreadyAccepted(fingerprint:String):Boolean =
        fingerprint.isNotBlank() && fingerprint in acceptedFingerprints

    fun acceptSaved(fingerprint:String):Boolean {
        require(fingerprint.length==64 && fingerprint.all {
            it in '0'..'9' || it in 'a'..'f'
        }) { "Invalid ephemeral photo fingerprint" }
        return acceptedFingerprints.add(fingerprint)
    }

    fun clear() = acceptedFingerprints.clear()

    val acceptedCount:Int get()=acceptedFingerprints.size
}

/**
 * A reviewer confirmation is a procedural guard, not independent scientific
 * validation of the reference label. No meal can be created from this screen.
 */
internal fun maySavePhotoQaResult(
    sample:PhotoQaSample?,
    referenceConfirmed:Boolean,
    fingerprint:String?,
    session:PhotoQaSessionDedup
):Boolean = sample!=null && referenceConfirmed &&
    fingerprint!=null && !session.alreadyAccepted(fingerprint)
