package org.autojs.plugin.browser.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BrowserResult(
    val success: Boolean,
    val code: String = "",
    val message: String = "",
    val value: String = ""
) : Parcelable