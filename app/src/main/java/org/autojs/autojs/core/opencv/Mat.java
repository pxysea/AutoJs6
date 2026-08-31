package org.autojs.autojs.core.opencv;

import androidx.annotation.NonNull;
import org.opencv.core.CvType;
import org.opencv.core.Range;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;

public class Mat extends org.opencv.core.Mat {

    private volatile boolean mReleased;

    private static final Method nClone = findMethod("n_clone", Long.TYPE);
    private static final Method nOnes = findMethod("n_ones", Integer.TYPE, Integer.TYPE, Integer.TYPE);
    private static final Method nRelease = findMethod("n_release", Long.TYPE);

    public Mat() {
        super();
    }

    public Mat(long addr) {
        super(addr);
    }

    public Mat(int rows, int cols, int type) {
        super(rows, cols, type);
    }

    public Mat(Size size, int type) {
        super(size, type);
    }

    public Mat(int rows, int cols, int type, Scalar s) {
        super(rows, cols, type, s);
    }

    public Mat(Size size, int type, Scalar s) {
        super(size, type, s);
    }

    public Mat(Mat m, Range rowRange, Range colRange) {
        super(m, rowRange, colRange);
    }

    public Mat(Mat m, Range rowRange) {
        super(m, rowRange);
    }

    public Mat(Mat m, Rect roi) {
        super(m, roi);
    }

    public Mat(int rows, int cols, int type, ByteBuffer data) {
        super(rows, cols, type, data);
    }

    public Mat(int rows, int cols, int type, ByteBuffer data, long step) {
        super(rows, cols, type, data, step);
    }

    public Mat(org.opencv.core.Mat opencvMat, Range rowRange) {
        super(opencvMat, rowRange);
    }

    public Mat(org.opencv.core.Mat opencvMat, Range rowRange, Range colRange) {
        super(opencvMat, rowRange, colRange);
    }

    public Mat(org.opencv.core.Mat opencvMat, Rect rect) {
        super(opencvMat, rect);
    }

    public Mat(org.opencv.core.Mat opencvMat, Range[] ranges) {
        super(opencvMat, ranges);
    }

    public Mat(int[] sizes, int type) {
        super(sizes, type);
    }

    public Mat(int[] sizes, int type, Scalar scalar) {
        super(sizes, type, scalar);
    }

    private static Method findMethod(final String s, final Class<?>... array) {
        try {
            final Method declaredMethod = org.opencv.core.Mat.class.getDeclaredMethod(s, array);
            declaredMethod.setAccessible(true);
            return declaredMethod;
        } catch (final NoSuchMethodException ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public Mat convertTo(int type) {
        return convertTo(type, false);
    }

    public Mat convertTo(int type, boolean isRelease) {
        Mat tmp = new Mat();
        convertTo(tmp, type);
        if (type() == CvType.CV_8UC4 && type == CvType.CV_8UC3) {
            Imgproc.cvtColor(this, tmp, Imgproc.COLOR_BGRA2BGR);
        } else if (type() == CvType.CV_8UC3 && type == CvType.CV_8UC4) {
            Imgproc.cvtColor(this, tmp, Imgproc.COLOR_BGR2BGRA);
        }
        if (isRelease) {
            release();
        }
        return tmp;
    }

    private static <T> T invokeMethod(final Method method, final Object... array) {
        try {
            return (T) method.invoke(null, array);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static Mat ones(final int size_width, final int size_height, final int type) {
        return new Mat(invokeMethod(nOnes, size_width, size_height, type));
    }

    @NonNull
    @Override
    public Mat clone() {
        return new Mat(n_clone(super.nativeObj));
    }

    protected long n_clone(long addr) {
        try {
            Object cloned = nClone.invoke(this, addr);
            if (cloned != null) {
                return (long) cloned;
            }
            throw new Exception("Cloned is null");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    protected static Method n_release() {
        return nRelease;
    }

    public boolean isReleased() {
        return mReleased;
    }

    @Override
    public void release() {
        if (!mReleased) {
            synchronized (this) {
                if (!mReleased) {
                    super.release();
                    mReleased = true;
                }
            }
        }
    }

    // @Fix by Claude on Aug 31, 2026, following an OOM report caused by leaked native Mat buffers.
    //  ! This override used to have an empty body, which unconditionally suppressed the
    //  ! GC-time safety net that org.opencv.core.Mat.finalize() normally provides.
    //  ! Since the PhantomReference-based Cleaner mechanism (org.autojs.autojs.core.cleaner.Cleaner)
    //  ! was removed for issue #372, there has been NO remaining mechanism to reclaim the native
    //  ! pixel buffer of a Mat whose release() was never called (e.g. due to a script exception,
    //  ! an early return on some code path, or simply a forgotten release() call in user script
    //  ! code). Native memory is invisible to the JVM heap, so the GC feels no pressure to collect
    //  ! these objects either; the leak is therefore permanent and unbounded for the process
    //  ! lifetime, which can eventually starve the whole device of memory (not just this app),
    //  ! occasionally severe enough on some devices/ROMs to trigger a system-wide freeze or reboot.
    //  !
    //  ! release() is idempotent (guarded by `mReleased` and `synchronized`), so calling it again
    //  ! here is a safe no-op when the caller already released explicitly. super.finalize() is
    //  ! still invoked afterwards so the native Mat header itself (not just its pixel data) is
    //  ! properly deleted by the upstream OpenCV implementation.
    //  !
    //  ! zh-CN:
    //  ! 此前该方法为空实现, 无条件屏蔽了 org.opencv.core.Mat.finalize() 原本提供的
    //  ! GC 阶段兜底回收机制. 自 issue #372 移除基于 PhantomReference 的 Cleaner 机制
    //  ! (org.autojs.autojs.core.cleaner.Cleaner) 后, 对于那些 release() 从未被调用的 Mat
    //  ! (例如脚本抛出异常/某条代码路径提前返回/用户脚本忘记调用 release() 等情况),
    //  ! 已不存在任何机制回收其原生像素缓冲区. 原生内存对 JVM 堆不可见, GC 也不会因此
    //  ! 感受到内存压力而主动回收这些对象, 泄漏将随进程生命周期无限累积, 最终可能耗尽
    //  ! 整个设备的内存 (而不仅仅是本应用), 在部分设备/ROM 上足以引发系统级卡死甚至重启.
    //  !
    //  ! release() 具备幂等性 (由 `mReleased` 与 synchronized 保护), 因此在调用方已显式
    //  ! release() 的情况下, 此处再次调用是安全的空操作. 之后仍会调用 super.finalize(),
    //  ! 以便上游 OpenCV 实现正确删除原生 Mat 对象本身 (而不仅是其像素数据).
    @Override
    protected void finalize() throws Throwable {
        try {
            release();
        } finally {
            super.finalize();
        }
    }

}
