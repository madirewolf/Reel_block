package com.reelblock.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/**
 * The launcher icon to open Instagram with: it turns the blocker on,
 * then starts Instagram. The service turns itself off again after you
 * leave Instagram, so it is not running when you pay with other apps.
 */
class LaunchInstagramActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccessibilityToggle.enable(this)) {
            Toast.makeText(this, R.string.launch_needs_grant, Toast.LENGTH_LONG).show()
        }
        val intent: Intent? = listOf("com.instagram.android", "com.instagram.lite")
            .firstNotNullOfOrNull { packageManager.getLaunchIntentForPackage(it) }
        if (intent != null) startActivity(intent)
        else Toast.makeText(this, R.string.launch_no_instagram, Toast.LENGTH_LONG).show()
        finish()
    }
}
