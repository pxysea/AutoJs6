package org.autojs.plugin.browser.api;

import org.autojs.plugin.browser.api.BrowserOptions;
import org.autojs.plugin.browser.api.BrowserResult;
import org.autojs.plugin.browser.api.IBrowserCallback;

interface IBrowserService {

    void open(String url, IBrowserCallback callback);

    void back(IBrowserCallback callback);

    void forward(IBrowserCallback callback);

    void reload(IBrowserCallback callback);

    void getUrl(IBrowserCallback callback);

    void getTitle(IBrowserCallback callback);

    void evaluate(String javascript, IBrowserCallback callback);

    void click(String selector, IBrowserCallback callback);

    void type(String selector, String text, IBrowserCallback callback);

    void scroll(int x, int y, IBrowserCallback callback);

    void destroy();
}