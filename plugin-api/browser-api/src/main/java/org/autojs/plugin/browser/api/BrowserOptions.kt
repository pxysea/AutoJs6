package org.autojs.plugin.browser.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class BrowserOptions(
    val engine: String = "webview",
    val startUrl: String = "about:blank",
    val javaScriptEnabled: Boolean = true,
    val domStorageEnabled: Boolean = true,
    val acceptCookies: Boolean = true,
    val allowThirdPartyCookies: Boolean = true
) : Parcelable