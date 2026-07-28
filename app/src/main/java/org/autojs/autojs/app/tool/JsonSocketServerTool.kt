package org.autojs.autojs.app.tool

import android.annotation.SuppressLint
import android.content.Context
import org.autojs.autojs.util.Observers
import org.autojs.autojs.util.ViewUtils

class JsonSocketServerTool(context: Context) : AbstractJsonSocketTool(context) {

    override val isConnected
        get() = devPlugin.isServerSocketConnected

    override var isNormallyClosed
        get() = devPlugin.isServerSocketNormallyClosed
        set(state) {
            devPlugin.isServerSocketNormallyClosed = state
        }

    override fun connect() {
        // Dispose any previous subscription first to avoid accumulating
        // multiple live subscriptions across repeated connect() calls.
        // zh-CN: 先释放上一次的订阅, 避免多次 connect() 调用后残留多个仍然存活的订阅.
        connectionDisposable?.dispose()

        connectionDisposable = devPlugin
            .enableLocalServer()
            .subscribe(Observers.emptyConsumer()) {
                disconnect()
                ViewUtils.showToast(context, it.message)
                onConnectionException.accept(it)
            }

        isNormallyClosed = false
    }

    override fun connectIfNotNormallyClosed() {
        if (!isNormallyClosed) connect()
    }

    override fun disconnect() {
        devPlugin.disconnectJsonSocketServer()
        isNormallyClosed = true
    }

    override fun dispose() {
        disposeConnection() // now disposes both connectionDisposable and stateDisposable
    }

}