package com.scttech.android.kotlin.openmartialarts.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.time.Duration

/** Asks the camera app for a video. Not every camera app honors [limit]. */
class CaptureLimitedVideo(private val limit: Duration) : ActivityResultContracts.CaptureVideo() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).putExtra(MediaStore.EXTRA_DURATION_LIMIT, limit.inWholeSeconds.toInt())
}
