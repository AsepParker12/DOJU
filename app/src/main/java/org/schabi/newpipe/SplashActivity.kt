package org.schabi.newpipe

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** DOJU: opening animation, then straight into the app. */
class SplashActivity : AppCompatActivity() {

    private var opened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val splash = DojuSplashView(this)
        splash.onFinished = { openMain() }
        setContentView(splash)
        splash.post { splash.start() }
    }

    private fun openMain() {
        if (opened || isFinishing) return
        opened = true
        startActivity(Intent(this, MainActivity::class.java))
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
