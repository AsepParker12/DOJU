package org.schabi.newpipe

import android.content.Context

/**
 * DOJU no longer asks for an access code (removed 23 Dec 2026 at the
 * owner's request). Kept as a stub so existing call sites stay untouched;
 * the app is always unlocked.
 */
object AccessGate {

    fun isUnlocked(context: Context): Boolean = true

    fun tryUnlock(context: Context, code: String): Boolean = true
}
