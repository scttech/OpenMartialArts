package com.scttech.android.kotlin.openmartialarts.model

import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

/** Assumed when a video doesn't say. */
const val DEFAULT_FRAME_RATE = 30f

private const val MILLIS_PER_SECOND = 1000.0

/**
 * Where to seek to show the frame [frames] away from the one at [position]. Counted in whole frames,
 * so rounding to milliseconds doesn't add up over repeated steps.
 */
fun stepFrames(position: Duration, length: Duration, frameRate: Float, frames: Int): Duration {
    val current = (position.toDouble(DurationUnit.SECONDS) * frameRate).roundToLong()
    val target = ((current + frames) * MILLIS_PER_SECOND / frameRate).toLong().milliseconds
    return target.coerceIn(Duration.ZERO, length)
}
