package org.autojs.autojs.runtime

import org.autojs.autojs.annotation.ScriptInterface
import org.autojs.autojs.core.automator.UiObjectCollection
import org.autojs.autojs.engine.RhinoJavaScriptEngine
import org.autojs.autojs.util.RhinoUtils.callFunction
import org.autojs.autojs.util.RhinoUtils.newNativeArray
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.BoundFunction
import org.mozilla.javascript.Context
import org.mozilla.javascript.ImporterTopLevel
import org.mozilla.javascript.NativeArray
import org.mozilla.javascript.NativeJavaMethod
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.Undefined

/**
 * Created by Stardust on Jul 21, 2017.
 * Transformed by SuperMonster003 on Nov 7, 2023.
 * Modified by SuperMonster003 as of Feb 13, 2026.
 *
 * @Reference to aiselp (https://github.com/aiselp) on Nov 7, 2023.
 * https://github.com/kkevsekk1/AutoX/pull/529/commits/782f1c3c12dee64d9b1ad70aba462afaf60313a4#diff-b8e544bc658140f04a7fa7171cc938032f18c92495ca25bb08e2d2eb546b70f5
 */
class ScriptBridges : IScriptBridges {

    @get:ScriptInterface
    var engine: RhinoJavaScriptEngine? = null
        private set

    fun setup(engine: RhinoJavaScriptEngine) {
        this.engine = engine
    }

    fun setJavaPrimitiveWrap(b: Boolean) = useJsContext { cx ->
        cx.wrapFactory.isJavaPrimitiveWrap = b
    }

    fun isJavaPrimitiveWrap(): Boolean = useJsContext { cx ->
        cx.wrapFactory.isJavaPrimitiveWrap
    }

    override fun call(func: BaseFunction, target: Any?, args: Array<*>) = useJsContext { cx ->
        val scope = func.parentScope
        val niceScope = scope ?: ImporterTopLevel(cx)
        val niceArgs = args.map { Context.javaToJS(it, niceScope) }.toTypedArray()
        val thisObj = Context.javaToJS(target, niceScope) as? Scriptable ?: Undefined.SCRIPTABLE_UNDEFINED

        callFunction(engine?.runtime, func, niceScope, thisObj, niceArgs)
    }

    override fun toArray(o: Iterable<*>?): NativeArray = useJsContext { cx ->
        val scope = engine?.runtime?.topLevelScope ?: cx.initStandardObjects()
        cx.newArray(scope, o?.map { Context.javaToJS(it, scope) }?.toTypedArray()) as NativeArray
    }

    override fun asArray(listLike: Any): NativeArray = useJsContext { cx ->
        if (listLike is Iterable<*>) {
            return@useJsContext toArray(listLike)
        }
        if (listLike is UiObjectCollection) {
            val arr = toArray(listLike.nodes)
            val boundThis = Context.javaToJS(listLike, arr) as Scriptable
            // @Fix by Claude on Sep 2, 2026.
            // 原实现会把 UiObjectCollection 的全部 public 方法（含继承自 Object 的
            // iterator/wait/notify/notifyAll 等）都反射绑定为 arr 的同名属性。
            // 其中 "iterator" 这个名字与 Rhino NativeArray/Array.from 等内部机制
            // 用于解析迭代协议所依赖的属性/符号发生冲突：一旦 arr.put("iterator", ...)
            // 把它覆盖成 UiObjectCollection#iterator()（一个返回 java.util.Iterator
            // 的普通 Java 方法，而非 Rhino 期望的 JS 可调用迭代器工厂），
            // Array.from(arr) 在某些时序下（典型场景：脚本运行过程中才通过
            // find() 首次真正查找到目标控件，而不是脚本启动前该控件已经在界面上）
            // 会把返回值解析错乱甚至丢失，导致 waitForElement/findElement 拿到 null。
            // 这里跳过会与内置迭代协议冲突的方法名，避免其覆盖 arr 自身的迭代能力；
            // 同时顺带跳过 wait/notify/notifyAll 这几个从 Object 继承来的同步原语方法，
            // 它们绑定到 JS 数组上本就没有意义，保留只会带来同样风险。
            val skippedMethodNames = setOf("iterator", "wait", "notify", "notifyAll")
            listLike::class.java.methods.forEach {
                val name = it.name
                if (name in skippedMethodNames) {
                    return@forEach
                }
                val method = NativeJavaMethod(it, name)
                val bound = BoundFunction(cx, arr, method, boundThis, emptyArray())
                arr.put(name, arr, bound)
            }
            return@useJsContext arr
        }
        return@useJsContext newNativeArray()
    }

    override fun toString(obj: Any?): String =
        Context.toString(obj)

    override fun toPrimitive(obj: Any?): Any? = useJsContext { cx ->
        val scope = engine?.runtime?.topLevelScope ?: cx.initStandardObjects()
        Context.javaToJS(obj, scope)
    }

    private fun <T> useJsContext(f: (Context) -> T): T {
        val currentContext = Context.getCurrentContext()
        return try {
            val engine = engine ?: return f(Context.enter())
            // Enter Context via engine to ensure WrapFactory and AutoJsContext binding are installed.
            // zh-CN: 通过 engine 进入 Context, 确保 WrapFactory 与 AutoJsContext 绑定已安装.
            f(currentContext ?: engine.enterContext())
        } finally {
            currentContext ?: Context.exit()
        }
    }

}