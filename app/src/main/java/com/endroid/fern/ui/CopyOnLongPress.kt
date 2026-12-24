package com.endroid.fern.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics

/**
 * Long-press a row to copy its value. No ripple on a plain tap, and TalkBack gets the same action
 * through its long-click gesture.
 */
@Composable
internal fun Modifier.copyOnLongPress(label: String, value: String): Modifier {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val copy = {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        // Android 13 and newer show their own "copied" confirmation.
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
    return this
        .pointerInput(label, value) { detectTapGestures(onLongPress = { copy() }) }
        .semantics(mergeDescendants = true) { onLongClick(label = "Copy $label") { copy(); true } }
}
