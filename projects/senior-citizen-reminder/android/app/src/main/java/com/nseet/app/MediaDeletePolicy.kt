package com.nseet.app

/**
 * Which media files to delete when a reminder is deleted (2027-01-02).
 *
 * The "Also delete the recording from the phone" option is off by default, so
 * nothing is removed unless the user picks it. Files are named by reminder id
 * (videos/<id>.mp4, audios/<id>.m4a). A file is kept if another reminder still
 * refers to it.
 */
object MediaDeletePolicy {
    data class Plan(val video: Boolean, val audio: Boolean)

    fun plan(target: Reminder, all: List<Reminder>, deleteMedia: Boolean): Plan {
        if (!deleteMedia) return Plan(false, false)
        val seen = booleanArrayOf(false)
        val others = all.filter { if (!seen[0] && it === target) { seen[0] = true; false } else true }
        val videoShared = others.any { it.id == target.id || (it.hasVideo && it.id == target.id) }
        val audioShared = others.any { it.id == target.id || (it.hasAudio && it.id == target.id) }
        return Plan(
            video = target.hasVideo && !videoShared,
            audio = target.hasAudio && !audioShared,
        )
    }

    /** True when another reminder still points at the same media file. */
    fun referencedByOther(target: Reminder, all: List<Reminder>, video: Boolean): Boolean =
        all.any { it.id != target.id && it.id == target.id && (if (video) it.hasVideo else it.hasAudio) }
}
