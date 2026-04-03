package com.apk.claw.android.utils

import android.util.Log

object XLog {
    private var DEBUG = true

    fun setDEBUG(debug: Boolean) {
        DEBUG = debug
    }

    @JvmStatic
    fun i(tag: String?, msg: String?) {
        if (DEBUG && msg != null) Log.i(tag, msg)
    }

    fun i(tag: String?, msg: String?, tr: Throwable?) {
        if (DEBUG) Log.i(tag, msg, tr)
    }

    @JvmStatic
    fun d(tag: String?, msg: String?) {
        if (DEBUG && msg != null) Log.d(tag, msg)
    }

    fun d(tag: String?, msg: String?, tr: Throwable?) {
        if (DEBUG) Log.d(tag, msg, tr)
    }

    @JvmStatic
    fun e(tag: String?, msg: String?) {
        if (msg != null) Log.e(tag, msg)
    }

    @JvmStatic
    fun e(tag: String?, msg: String?, tr: Throwable?) {
        Log.e(tag, msg, tr)
    }

    fun e(tag: String?, tr: Throwable?) {
        Log.e(tag, "", tr)
    }

    @JvmStatic
    fun w(tag: String?, msg: String?) {
        if (DEBUG && msg != null) Log.w(tag, msg)
    }

    @JvmStatic
    fun w(tag: String?, msg: String?, tr: Throwable?) {
        if (DEBUG) Log.w(tag, msg, tr)
    }

    fun w(tag: String?, tr: Throwable?) {
        if (DEBUG) Log.w(tag, tr)
    }

    fun v(tag: String?, msg: String?) {
        if (DEBUG && msg != null) Log.v(tag, msg)
    }

    fun v(tag: String?, msg: String?, tr: Throwable?) {
        if (DEBUG) Log.v(tag, msg, tr)
    }

    fun wtf(tag: String?, msg: String?) {
        if (DEBUG) Log.wtf(tag, msg)
    }

    fun wtf(tag: String?, msg: String?, tr: Throwable?) {
        if (DEBUG) Log.wtf(tag, msg, tr)
    }

    fun wtf(tag: String?, tr: Throwable) {
        if (DEBUG) Log.wtf(tag, tr)
    }
}
