package org.schabi.newpipe

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.util.ExtractorHelper

/**
 * DOJU opening animation: frames taken directly from the DOJU logo
 * video the user supplied, so the motion, letterforms and colours are
 * exactly the video's. The video runs 5 seconds with a long hold at
 * the end; playback here is tightened to about 2.6 seconds.
 */
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var opened = false
    private var frame = 1
    private var frameLines: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(0xFFF7F3E3.toInt())
        }
        setContentView(image)
        prefetchHome()
        frameLines = try {
            assets.open("doju_splash.txt").bufferedReader().readLines()
        } catch (e: Exception) {
            emptyList()
        }
        if (frameLines.isEmpty()) openMain() else showFrame(image)
    }

    // DOJU: fetch the home feed while the opening animation plays, so
    // Home is already there when the animation ends.
    private fun prefetchHome() {
        Thread {
            try {
                val service = NewPipe.getService(0)
                val kioskId = service.kioskList.defaultKioskId
                val url = service.kioskList
                    .getListLinkHandlerFactoryByType(kioskId).fromId(kioskId).url
                ExtractorHelper.getKioskInfo(0, url, false)
                    .subscribe({ }, { })
            } catch (e: Exception) {
                // Home will load normally if prefetch fails.
            }
        }.start()
    }

    private fun showFrame(image: ImageView) {
        if (isFinishing) return
        try {
            val bytes = Base64.decode(frameLines[frame - 1], Base64.DEFAULT)
            image.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        } catch (e: Exception) {
            openMain()
            return
        }
        if (frame >= FRAME_COUNT) {
            handler.postDelayed({ openMain() }, HOLD_MS)
        } else {
            frame++
            handler.postDelayed({ showFrame(image) }, FRAME_MS)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun openMain() {
        if (opened || isFinishing) return
        opened = true
        startActivity(Intent(this, MainActivity::class.java))
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    companion object {
        private const val FRAME_COUNT = 57
        private const val FRAME_MS = 42L
        private const val HOLD_MS = 220L
    }
}
