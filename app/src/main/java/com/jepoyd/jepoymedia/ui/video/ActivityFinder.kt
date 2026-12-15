
package com.jepoyd.jepoymedia.ui.video

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

internal fun findActivity(context: Context): Activity? {
    return when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }
}
