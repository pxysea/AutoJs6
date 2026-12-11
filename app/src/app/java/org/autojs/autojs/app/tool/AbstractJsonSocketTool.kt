package org.autojs.autojs.app.tool

import android.content.Context
import android.content.DialogInterface
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.disposables.Disposable
import io.reactivex.functions.Consumer
import org.autojs.autojs.AutoJs
import org.autojs.autojs.ui.main.drawer.SocketItemHelper

/**
 * Created by SuperMonster003 on Jun 24, 2022.
 * Modified by SuperMonster003 as of Jan 17, 2026.
 */
abstract class AbstractJsonSocketTool(final override val context: Context) : SocketItemHelper {

    protected val devPlugin by lazy { AutoJs.instance.devPluginService }

    @JvmField
    protected var stateDisposable: Disposable? = null

    // Collects all "fire-and-forget" subscriptions created by connect attempts,
    // DNS resolution, etc., so they can be cancelled together when this tool
    // is disposed (e.g. on Activity destroy), instead of leaking indefinitely.
    // zh-CN: 汇总所有"发射后不管"的订阅 (连接尝试/DNS 解析等),
    // 以便在该工具被 dispose 时 (如 Activity 销毁) 统一取消, 而不是无限期泄漏.
    protected val disposables = CompositeDisposable()

    @JvmField
    protected var onConnectionException: Consumer<in Throwable> = Consumer { }

    @JvmField
    protected var onConnectionDialogDismissed = DialogInterface.OnDismissListener { }

    internal abstract fun connectIfNotNormallyClosed()

    fun setOnConnectionException(consumer: Consumer<in Throwable>) {
        onConnectionException = consumer
    }

    fun setStateDisposable(disposable: Disposable?) {
        stateDisposable = disposable
    }

    fun setOnConnectionDialogDismissed(dialog: DialogInterface.OnDismissListener) {
        onConnectionDialogDismissed = dialog
    }

    // Central cleanup entry point; subclasses call this from their own dispose().
    // zh-CN: 统一的清理入口, 供子类在自己的 dispose() 中调用.
    protected open fun disposeConnection() {
        disposables.clear() // clear(), not dispose(): keeps the container reusable
        stateDisposable?.dispose()
        stateDisposable = null
    }

}