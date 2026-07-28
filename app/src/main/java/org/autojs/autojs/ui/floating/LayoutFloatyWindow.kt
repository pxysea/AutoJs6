package org.autojs.autojs.ui.floating

import android.content.Context
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import org.autojs.autojs.app.AppLevelThemeDialogBuilder
import org.autojs.autojs.util.DialogUtils.showAdaptive
import org.autojs.autojs.core.accessibility.Capture
import org.autojs.autojs.core.accessibility.NodeInfo
import org.autojs.autojs.core.accessibility.WindowInfo
import org.autojs.autojs.core.accessibility.WindowInfo.Companion.WindowInfoDataItem
import org.autojs.autojs.core.accessibility.WindowInfo.Companion.WindowInfoDataSummary
import org.autojs.autojs.core.accessibility.WindowInfo.Companion.WindowInfoOrderDataItem
import org.autojs.autojs.core.accessibility.WindowInfo.Companion.WindowInfoRootNodeDataItem
import org.autojs.autojs.core.accessibility.WindowInfo.Companion.parseWindowType
import org.autojs.autojs.ui.enhancedfloaty.FloatyService
import org.autojs.autojs.ui.floating.layoutinspector.LayoutBoundsFloatyWindow
import org.autojs.autojs.ui.floating.layoutinspector.LayoutBoundsView
import org.autojs.autojs.ui.floating.layoutinspector.LayoutHierarchyFloatyWindow
import org.autojs.autojs.ui.floating.layoutinspector.NodeInfoView
import org.autojs.autojs.ui.widget.BubblePopupMenu
import org.autojs.autojs6.R
import java.lang.ref.WeakReference
import kotlin.reflect.KFunction0

abstract class LayoutFloatyWindow(
    private val capture: Capture,
    private val context: Context,
    private val isServiceRelied: Boolean,
) : FullScreenFloatyWindow() {

    protected abstract val popMenuActions: List<Pair<Int, KFunction0<Unit>>?>

    // 使用 WeakReference 避免长期持有 Context
    private var mServiceContextRef: WeakReference<Context>? = null

    // 使用可空变量替代 lazy，便于清理
    private var mNodeInfoView: NodeInfoView? = null
    private var mNodeInfoDialog: android.app.Dialog? = null

    // 使用 WeakReference 避免持有大量数据
    private var mLayoutSelectedNodeRef: WeakReference<NodeInfo>? = null

    // 持有 popup menu 引用以便清理
    private var mBubblePopupMenu: BubblePopupMenu? = null

    // 标记是否已销毁
    private var isDestroyed = false

    fun onCreate(floatyService: FloatyService) {
        if (isDestroyed) return
        mServiceContextRef = WeakReference(
            if (isServiceRelied) ContextThemeWrapper(floatyService, R.style.AppTheme)
            else context
        )
    }

    private fun getServiceContext(): Context? = mServiceContextRef?.get()

    fun setLayoutSelectedNode(selectedNode: NodeInfo?) {
        // 清理旧的引用
        mLayoutSelectedNodeRef?.clear()
        mLayoutSelectedNodeRef = if (selectedNode != null) {
            WeakReference(selectedNode)
        } else {
            null
        }
    }

    protected fun getLayoutSelectedNode(): NodeInfo? = mLayoutSelectedNodeRef?.get()

    protected fun getBubblePopMenu(): BubblePopupMenu {
        // 清理旧的 popup menu
        mBubblePopupMenu?.dismiss()
        mBubblePopupMenu = null

        val context = getServiceContext() ?: return BubblePopupMenu(context, emptyList())

        val (keys, values) = popMenuActions.filterNotNull().unzip()
        val dividerPositions = mutableListOf<Int>()
        var realIndex = -1
        for (pair in popMenuActions) {
            if (pair != null) {
                realIndex += 1
                continue
            }
            dividerPositions.add(realIndex)
        }

        return BubblePopupMenu(context, keys.map { context.getString(it) }, dividerPositions)
            .apply {
                setOnItemClickListener { _: View?, position: Int ->
                    dismiss()
                    values.elementAtOrNull(position)?.invoke()
                }
                width = ViewGroup.LayoutParams.WRAP_CONTENT
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            .also { mBubblePopupMenu = it }
    }

    protected fun showNodeInfo() {
        val context = getServiceContext() ?: return
        val selectedNode = getLayoutSelectedNode() ?: return

        // 清理旧的 dialog
        dismissNodeInfoDialog()

        // 创建新的 NodeInfoView（非空）
        val nodeInfoView = NodeInfoView(context).apply {
            setNodeInfo(selectedNode)
        }
        mNodeInfoView = nodeInfoView

        mNodeInfoDialog = AppLevelThemeDialogBuilder(context)
            .customView(nodeInfoView, false)  // 使用局部变量，确保非空
            .build()
            .also {
                it.window?.setType(FloatyWindowManger.getWindowType())
                it.setOnDismissListener {
                    // 清理资源
                    cleanupNodeInfoResources()
                }
            }

        mNodeInfoDialog?.show()
    }

    private fun dismissNodeInfoDialog() {
        try {
            mNodeInfoDialog?.dismiss()
        } catch (e: Exception) {
            // 忽略
        }
        cleanupNodeInfoResources()
    }

    private fun cleanupNodeInfoResources() {
        mNodeInfoView?.apply {
            // 清理 NodeInfoView 中的资源
            cleanup()
        }
        mNodeInfoView = null
        mNodeInfoDialog = null
    }

    protected fun showLayoutBounds() {
        close()
        LayoutBoundsFloatyWindow(capture, context, isServiceRelied)
            .apply {
                getLayoutSelectedNode()?.let { setLayoutSelectedNode(it) }
            }
            .let { FloatyService.addWindow(it) }
    }

    protected fun showLayoutHierarchy() {
        close()
        LayoutHierarchyFloatyWindow(capture, context, isServiceRelied)
            .apply {
                getLayoutSelectedNode()?.let { setLayoutSelectedNode(it) }
            }
            .let { FloatyService.addWindow(it) }
    }

    protected fun generateCode() {
        val context = getServiceContext() ?: return
        val selectedNode = getLayoutSelectedNode()
        CodeGenerateDialog(context, capture.root, selectedNode)
            .build()
            .showAdaptive()
    }

    protected fun switchWindow() {
        val context = getServiceContext() ?: return
        val windows = capture.windows
        val windowInfoList = windows.map { win: WindowInfo ->
            WindowInfoDataSummary(
                win,
                title = WindowInfoDataItem(
                    context.getString(R.string.text_captured_window_info_title),
                    win.title,
                    context.getString(R.string.text_captured_window_info_title_null)
                ),
                order = WindowInfoOrderDataItem(
                    context.getString(R.string.text_captured_window_info_order),
                    win.order
                ),
                type = WindowInfoDataItem(
                    context.getString(R.string.text_captured_window_info_type),
                    parseWindowType(context, win.type),
                    context.getString(R.string.text_captured_window_info_type_unknown)
                ),
                packageName = WindowInfoDataItem(
                    context.getString(R.string.text_captured_window_info_package_name),
                    win.packageName,
                    context.getString(R.string.text_captured_window_info_package_name_unknown)
                ),
                rootNode = WindowInfoRootNodeDataItem(
                    context.getString(R.string.text_captured_window_info_root_node),
                    win.rootClassName,
                    context.getString(R.string.text_captured_window_info_root_node_unknown)
                ),
            )
        }

        // 限制列表大小，防止 OOM
        val limitedList = if (windowInfoList.size > 50) {
            windowInfoList.take(50)
        } else {
            windowInfoList
        }

        val builder = WindowSwitchingDialog(context, limitedList).apply {
            sortItems(compareBy { it.order.rawValue })
        }
        val dialog = builder.build().showAdaptive()
        builder.itemsClickCallback = { _, position ->
            builder.itemList.getOrNull(position)?.window?.root?.let {
                dialog.dismiss()
                capture.root = it
                setLayoutSelectedNode(null)
                showLayoutBounds()
            }
        }
    }

    protected fun excludeNode() {
        getLayoutSelectedNode()?.let {
            it.hidden = true
            setLayoutSelectedNode(null)
        }
    }

    protected fun excludeAllBoundsSameNode(layoutBoundsView: LayoutBoundsView) {
        getLayoutSelectedNode()?.let {
            layoutBoundsView.hideAllBoundsSameNode(it)
            setLayoutSelectedNode(null)
        }
    }

    companion object {

        @JvmStatic
        protected val SPLIT_LINE: Nothing? = null

    }

    override fun close() {
        // 清理所有资源
        cleanupResources()
        super.close()
        FloatyService.removeWindow(this)
    }

    /**
     * 清理所有资源，防止 OOM
     */
    private fun cleanupResources() {
        // 标记已销毁
        isDestroyed = true

        // 清理 NodeInfo Dialog
        dismissNodeInfoDialog()

        // 清理 PopupMenu
        mBubblePopupMenu?.dismiss()
        mBubblePopupMenu = null

        // 清理选中的 Node 引用
        mLayoutSelectedNodeRef?.clear()
        mLayoutSelectedNodeRef = null

        // 清理 Context 引用
        mServiceContextRef?.clear()
        mServiceContextRef = null

        // 清理 popMenuActions 中的 Lambda 引用
        // 由于 popMenuActions 是抽象属性，由子类实现
        // 子类需要在清理时处理
    }

    /**
     * 子类可以重写此方法清理额外的资源
     */
    protected open fun onCleanup() {
        // 子类实现
    }

    // override fun onWindowRemoved() {
    //     super.onWindowRemoved()
    //     // 确保资源被清理
    //     cleanupResources()
    // }

}