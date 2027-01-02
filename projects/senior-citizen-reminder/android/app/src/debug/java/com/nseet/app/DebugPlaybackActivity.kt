package com.nseet.app

import android.os.Bundle

/** DEBUG ONLY: opens the video playback dialog for a reminder that has a recording. */
class DebugPlaybackActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra("id")
        val r = store.loadReminders().firstOrNull { it.id == id }
        if (r == null) {
            finish()
            return
        }
        openVideo(r)
    }
}
