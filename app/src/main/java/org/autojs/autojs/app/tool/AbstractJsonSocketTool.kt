package org.autojs.autojs.app.tool

import android.content.Context
import android.content.DialogInterface
import io.reactivex.disposables.Disposable
import io.reactivex.functions.Consumer
import org.autojs.autojs.AutoJs
import org.autojs.autojs.ui.main.drawer.SocketItemHelper

/**
 * Created by SuperMonster003 on Jun 24, 2022.
 * Modified by SuperMonster003 as of Jan 17, 2026.
 */
abstract class AbstractJsonSocketTool(
    context: Context,
) : SocketItemHelper {

    // Use application context to avoid retaining any Activity indirectly,
    // as this tool's lifecycle (via devPlugin) can outlive the Activity.
    // zh-CN: 使用 ApplicationContext, 避免间接持有 Activity ——
    // 该工具类的实际生命周期 (依托 devPlugin) 可能长于 Activity.
    final override val context: Context = context.applicationContext

    protected val devPlugin by lazy { AutoJs.instance.devPluginService }

    @JvmField
    protected var stateDisposable: Disposable? = null

    // Holds the Disposable returned by connect()'s subscribe() call,
    // so it can be properly disposed instead of leaking forever.
    // zh-CN: 保存 connect() 中 subscribe() 返回的 Disposable,
    // 以便能够正确释放, 而不是任由其无限期存活导致泄漏.
    @JvmField
    protected var connectionDisposable: Disposable? = null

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

    // Central cleanup entry point for subclasses to call from their own dispose().
    // zh-CN: 统一的清理入口, 供子类在自己的 dispose() 中调用.
    protected open fun disposeConnection() {
        connectionDisposable?.dispose()
        connectionDisposable = null
        stateDisposable?.dispose()
        stateDisposable = null
    }

}