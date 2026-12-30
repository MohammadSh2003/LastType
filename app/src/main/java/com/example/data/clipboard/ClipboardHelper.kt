package com.example.data.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle

class ClipboardHelper(context: Context) {
    private val clipboardManager =
        context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    fun copyText(text: String, markSensitive: Boolean = false, label: String = "CopyNevis"): Boolean {
        return runCatching {
            val clip = ClipData.newPlainText(label, text)
            if (markSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                clip.description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
            clipboardManager.setPrimaryClip(clip)
            true
        }.getOrDefault(false)
    }

    fun clearClipboard() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboardManager.clearPrimaryClip()
            } else {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    fun readCurrentText(): String? {
        return runCatching {
            if (!clipboardManager.hasPrimaryClip()) return@runCatching null
            val clip = clipboardManager.primaryClip ?: return@runCatching null
            if (clip.itemCount == 0) return@runCatching null
            val text = clip.getItemAt(0).text?.toString()
            if (text.isNullOrEmpty()) null else text
        }.getOrNull()
    }
}
