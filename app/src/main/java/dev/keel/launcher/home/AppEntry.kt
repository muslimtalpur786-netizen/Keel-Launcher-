package dev.keel.launcher.home

import android.content.ComponentName
import android.graphics.drawable.Drawable
import android.os.UserHandle

data class AppEntry(
    val label: String,
    val pkg: String,
    val component: ComponentName,
    val icon: Drawable,
    val installTime: Long = 0L,
    val user: UserHandle? = null,
    val isWorkProfile: Boolean = false,
)
