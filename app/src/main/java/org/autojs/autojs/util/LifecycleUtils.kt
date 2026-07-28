package org.autojs.autojs.util

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.fragment.app.FragmentActivity

/**
 * Run [block] exactly once when the activity is destroyed, then detach the observer.
 * zh-CN: 在 Activity 销毁时执行一次 [block], 随后自动移除该 observer 自身,
 * 常用于清理以 Activity 为 key 的静态缓存 (如 WeakHashMap), 避免因 value 反向强引用
 * key 而导致缓存条目永久无法回收.
 */
fun FragmentActivity.doOnDestroyOnce(block: () -> Unit) {
    lifecycle.addObserver(object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) {
            block()
            owner.lifecycle.removeObserver(this)
        }
    })
}