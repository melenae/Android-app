package com.tools.toolapp_v2

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileDebugLog {
    private const val TAG = "ToolAppDebug"
    private const val FILE_NAME = "toolapp_debug.log"
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun clear(context: Context) {
        runCatching {
            File(context.applicationContext.filesDir, FILE_NAME).writeText("")
        }
    }

    fun d(context: Context, message: String, tr: Throwable? = null) {
        val line = buildString {
            append(formatter.format(Date()))
            append(" | ")
            append(message)
            if (tr != null) {
                append(" | ")
                append(Log.getStackTraceString(tr))
            }
        }
        Log.d(TAG, line)
        runCatching {
            File(context.applicationContext.filesDir, FILE_NAME).appendText(line + "\n")
        }
    }

    fun d(message: String, tr: Throwable? = null) {
        val ctx = appContext
        if (ctx != null) {
            d(ctx, message, tr)
            return
        }
        if (tr == null) Log.d(TAG, message) else Log.d(TAG, message, tr)
    }
}
