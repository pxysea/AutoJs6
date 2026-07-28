package org.autojs.autojs.runtime.api

import android.Manifest
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import org.autojs.autojs.permission.PostNotificationsPermission
import org.autojs.autojs.util.IntentUtils.startSafely
import org.autojs.autojs.util.RomUtils
import org.autojs.autojs.util.doOnDestroyOnce
import java.util.WeakHashMap

class Permissions(private val context: Context) {

    var postNotifications: IPermissionToggleable? = null
    var notificationAccess: IPermissionToggleable? = null
    var usageStatesAccess: IPermissionToggleable? = null
    var ignoreBatteryOptimizations: IPermissionToggleable? = null
    var backgroundStart = object : IPermissionToggleable {
        override val description = "后台弹出界面 / Start in background"
        override fun has() = RomUtils.isBackgroundStartGranted(context)
        override fun config() {
            when {
                RomUtils.isMiui() -> {
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        setClassName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.permissions.PermissionsEditorActivity",
                        )
                        putExtra("extra_pkgname", context.packageName)
                    }.startSafely(context)
                }
                else -> super.config()
            }
        }
    }
    var displayOverOtherApps: IPermissionToggleable? = null
    var writeSystemSettings: IPermissionToggleable? = null
    var writeSecuritySettings: IPermissionToggleable? = null
    var projectMediaAccess: IPermissionToggleable? = null
    val isBackgroundStartGranted: Boolean
        get() = RomUtils.isBackgroundStartGranted(context)

    // TODO by SuperMonster003 on Aug 28, 2023.

    /* permissions.postNotifications */
    /* permissions.notificationAccess */
    /* permissions.usageStatesAccess */
    /* permissions.ignoreBatteryOptimizations */
    /* permissions.backgroundStart */
    /* permissions.displayOverOtherApps */
    /* permissions.writeSystemSettings */
    /* permissions.writeSecuritySettings */
    /* permissions.projectMediaAccess */

    companion object {

        private val TAG = Permissions::class.java.simpleName

        /**
         * Cache activity result launchers per activity instance.
         * zh-CN: 按 Activity 实例缓存 ActivityResultLauncher, 避免在 RESUMED 时重复 register 导致崩溃.
         *
         * NOTE: WeakHashMap 的 key 弱引用在此处并不能真正防止泄漏——
         * value (launcher) 通过 ActivityResultRegistry 反向强引用了 key (activity),
         * 形成闭环强引用, 导致 entry 实际上永远不会被回收。
         * 因此必须在 [registerRequestMultiplePermissionsLauncher] 中显式监听
         * Activity 的 onDestroy 并手动 remove, 不能依赖 WeakHashMap 自动清理。
         */
        private val requestMultiplePermissionsLauncherCache =
            WeakHashMap<FragmentActivity, ActivityResultLauncher<Array<String>>>()

        @JvmStatic
        fun registerRequestMultiplePermissionsLauncher(activity: FragmentActivity): ActivityResultLauncher<Array<String>> {
            getRegisteredRequestMultiplePermissionsLauncher(activity)?.let { return it }

            val launcher = activity.registerForActivityResult(RequestMultiplePermissions()) { resultMap ->
                for ((key: String, isGranted: Boolean) in resultMap) {
                    Log.d(TAG, "$key: $isGranted")
                    when (key) {
                        Manifest.permission.POST_NOTIFICATIONS -> {
                            PostNotificationsPermission.postNotificationsResultCallbackCache.remove(activity)?.invoke(isGranted)
                            break
                        }
                    }
                }
            }

            requestMultiplePermissionsLauncherCache[activity] = launcher

            // // Explicitly release the cache entry once the activity is destroyed.
            // // zh-CN: Activity 销毁后立刻手动清理缓存, 切断 launcher → registry → activity
            // // 的强引用闭环, 否则每次 Activity 重建都会残留一份且永不释放, 最终导致 OOM.
            // activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            //     override fun onDestroy(owner: LifecycleOwner) {
            //         requestMultiplePermissionsLauncherCache.remove(activity)
            //         PostNotificationsPermission.postNotificationsResultCallbackCache.remove(activity)
            //         owner.lifecycle.removeObserver(this)
            //     }
            // })

            activity.doOnDestroyOnce {
                requestMultiplePermissionsLauncherCache.remove(activity)
                PostNotificationsPermission.postNotificationsResultCallbackCache.remove(activity)
            }

            return launcher
        }

        @JvmStatic
        fun getRegisteredRequestMultiplePermissionsLauncher(activity: FragmentActivity): ActivityResultLauncher<Array<String>>? {
            return requestMultiplePermissionsLauncherCache[activity]
        }

        @JvmStatic
        fun getRequestMultiplePermissionsLauncher(activity: FragmentActivity): ActivityResultLauncher<Array<String>> {
            getRegisteredRequestMultiplePermissionsLauncher(activity)?.let { return it }

            if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                throw IllegalStateException(
                    "RequestMultiplePermissions launcher is not registered yet, and cannot be registered when state is " +
                            "${activity.lifecycle.currentState}. Register it in onCreate() via " +
                            "Permissions.registerRequestMultiplePermissionsLauncher(activity).",
                )
            }

            return registerRequestMultiplePermissionsLauncher(activity)
        }
    }

}