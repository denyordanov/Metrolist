package com.metrolist.shared.playback

import kotlin.concurrent.Volatile

/**
 * Live loudness of the low end of the playing audio, for visuals that move with the music.
 *
 * Platforms that can tap their PCM write here; everything else just reads zero.
 */
object AudioLevels {
    /** Set while a visual is on screen, so the audio thread only analyses PCM when someone looks. */
    @Volatile var listening: Boolean = false

    /** Bass energy relative to the recent peak, 0..1. */
    @Volatile var bass: Float = 0f

    /** Overall loudness relative to the recent peak, 0..1. */
    @Volatile var level: Float = 0f

    fun reset() {
        bass = 0f
        level = 0f
    }
}
