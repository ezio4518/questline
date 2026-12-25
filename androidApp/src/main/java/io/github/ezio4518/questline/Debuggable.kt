package io.github.ezio4518.questline

import android.content.Context
import android.content.pm.ApplicationInfo

/** True in the app that a developer runs, false in the one that users get. */
internal val Context.isDebuggable: Boolean
    get() = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
