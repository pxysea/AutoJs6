package org.autojs.plugin.browser.api;

import org.autojs.plugin.browser.api.BrowserResult;

oneway interface IBrowserCallback {

    void onResult(in BrowserResult result);
}