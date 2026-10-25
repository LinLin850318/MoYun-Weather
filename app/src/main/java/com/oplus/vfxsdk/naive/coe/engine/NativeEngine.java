package com.oplus.vfxsdk.naive.coe.engine;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.util.Log;
import android.view.Surface;
import com.oplus.vfxsdk.naive.coe.api.ITask;
import com.oplus.vfxsdk.naive.coe.api.TaskOptions;
import com.oplus.vfxsdk.naive.coe.engine.Event.Event;
import com.oplus.vfxsdk.naive.coe.engine.Event.EventCenter;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class NativeEngine extends NativeObject implements EventCenter.Listener {
    private static final String TAG = "VFX:NativeEngine";
    final ArrayList<NativeObject> mRetainedObjects;
    final Scene mScene;

    private static native void nativeAddCallback(long j, NativeCallback nativeCallback);

    private static native void nativeAddPass(long j, Material material, Pass pass);

    private static native void nativeAttachAssetManager(long j, AssetManager assetManager);

    private static native void nativeAttachClassLoader(long j, ClassLoader classLoader);

    private static native boolean nativeBind(long j, boolean z);

    private static native long nativeCreate(int i);

    private static native long nativeCreateEffect(long j, String str);

    private static native long nativeCreateEmitter(long j, String str);

    private static native long nativeCreateMaterial(long j);

    private static native long nativeCreateMesh(long j, ByteBuffer byteBuffer);

    private static native long nativeCreatePass(long j, String str, String str2, boolean z, int i, RenderStateInfo renderStateInfo);

    private static native long nativeCreatePostProcessor(long j);

    private static native long nativeCreateRenderObject(long j, String str, String str2, int i, boolean z, ByteBuffer byteBuffer, int i2, int i3);

    private static native long nativeCreateRenderTexture(long j, TexCreateInfo[] texCreateInfoArr);

    private static native long nativeCreateRenderer(long j, int i, boolean z);

    private static native long nativeCreateTexture1(long j, TexCreateInfo texCreateInfo);

    private static native long nativeCreateTransform(long j, float[] fArr);

    private static native long nativeCreateWindowSurface(long j, Surface surface);

    private static native void nativeDestroyEngine(long j);

    private static native void nativeEnableBlend(long j, RenderPass renderPass, boolean z, int i, int i2);

    private static native void nativeEnableRenderObject(long j, RenderPass renderPass, boolean z);

    private static native long[] nativeGetRenderObjects(long j, String str);

    private static native void nativeInitEngine(long j, String[] strArr);

    private static native int nativeLoadEffect(long j, String str, boolean z);

    private static native void nativeOnAnimEnd(long j, int i, String str);

    private static native void nativeOnAnimStart(long j, int i, String str);

    private static native void nativePostDraw(long j);

    private static native void nativePostEvent(long j, Event event);

    private static native void nativePostTask(long j, ITask iTask, TaskOptions taskOptions);

    private static native void nativeProcessFrame(long j, double d2);

    private static native void nativeReleaseObject(long j, long j2);

    private static native void nativeRemoveCallback(long j, NativeCallback nativeCallback);

    private static native void nativeRemoveCallbacks(long j);

    private static native void nativeResetScene(long j);

    private static native void nativeSendMessage(long j, Message message);

    private static native void nativeSetAnimListenedList(long j, String[] strArr);

    private static native void nativeSetBitmap(long j, Bitmap bitmap, String str);

    private static native long nativeSetCOEEngineLocked(long j);

    private static native void nativeSetCOEEngineUnlocked(long j, long j2);

    private static native void nativeSetFPS(long j, int i);

    private static native void nativeSetFilesCachePath(long j, String str);

    private static native void nativeSetMaterial(long j, NativeRenderer nativeRenderer, Material material);

    private static native void nativeSetMesh(long j, NativeRenderer nativeRenderer, Mesh mesh);

    private static native void nativeSetProperty(long j, Material material, int i, String str, Object[] objArr);

    private static native void nativeSetRenderTexture(long j, Pass pass, RenderTexture renderTexture);

    private static native void nativeSetRenderThreadName(long j, String str);

    private static native void nativeSetSceneOutputRtSize(long j, int i, int i2);

    private static native void nativeSetScreenSize(long j, int i, int i2);

    private static native void nativeSetSortingOrder(long j, RenderPass renderPass, int i, int i2);

    private static native void nativeSetSurface(long j, Surface surface, boolean z);

    private static native void nativeSetViewport(long j, int i, int i2);

    private static native void nativeStartEngine(long j);

    private static native void nativeStopEngine(long j);

    private static native void nativeTouchEvent(long j, int i, float f, float f2);

    private static native boolean nativeUnbind(long j);

    private static native int nativeUnloadEffect(long j, int i);

    public NativeEngine(int i) {
        super(0L);
        this.mRetainedObjects = new ArrayList<>();
        this.mScene = new Scene();
        Log.d(TAG, "lib built from commit: ");
        synchronized (this.mLock) {
            this.mNativeHandle = nativeCreate(i);
            this.mEngine = this;
        }
    }

    public NativeEngine() {
        super(0L);
        this.mRetainedObjects = new ArrayList<>();
        this.mScene = new Scene();
        Log.d(TAG, "lib built from commit: ");
        synchronized (this.mLock) {
            this.mNativeHandle = nativeCreate(0);
            this.mEngine = this;
        }
    }

    public void setNativeObjectLocked(NativeObject nativeObject) {
        synchronized (this.mLock) {
            try {
                if (this.mScene.inBinding()) {
                    this.mScene.addComponent(nativeObject);
                } else {
                    this.mRetainedObjects.add(nativeObject);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void releaseNativeObjects() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                long nativeSetCOEEngineLocked = nativeSetCOEEngineLocked(j);
                ArrayList<NativeObject> arrayList = this.mRetainedObjects;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    NativeObject nativeObject = arrayList.get(i);
                    i++;
                    nativeObject.release();
                }
                nativeSetCOEEngineUnlocked(this.mNativeHandle, nativeSetCOEEngineLocked);
                this.mRetainedObjects.clear();
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void initEngine(String[] strArr) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeInitEngine(j, strArr);
                }
                EventCenter.addListener(this);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void initEngine() {
        initEngine(new String[0]);
    }

    public void destroyEngine() {
        EventCenter.removeListener(this);
        this.mScene.removeAllComponents();
        releaseNativeObjects();
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeDestroyEngine(j);
                    this.mNativeHandle = 0L;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void startEngine() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeStartEngine(j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void stopEngine() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeStopEngine(j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setSurface(Surface surface) {
        setSurface(surface, false);
    }

    public void setSurface(Surface surface, boolean z) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetSurface(j, surface, z);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setViewport(int i, int i2) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetViewport(j, i, i2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setScreenSize(int i, int i2) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetScreenSize(j, i, i2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void attachAssetManager(AssetManager assetManager) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeAttachAssetManager(j, assetManager);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void attachClassLoader(ClassLoader classLoader) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeAttachClassLoader(j, classLoader);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setFilesCachePath(String str) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetFilesCachePath(j, str);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Deprecated
    public long createRenderObject(String str, String str2, int i, boolean z, ByteBuffer byteBuffer, int i2, int i3) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateRenderObject(j, str, str2, i, z, byteBuffer, i2, i3);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Deprecated
    public long createRenderObject(String str, String str2, int i, boolean z, ByteBuffer byteBuffer) {
        return createRenderObject(str, str2, i, z, byteBuffer, 0, 0);
    }

    @Deprecated
    public long createRenderObject(String str, String str2, int i, boolean z) {
        return createRenderObject(str, str2, i, z, null, 0, 0);
    }

    @Deprecated
    public long createRenderObject(String str, String str2) {
        return createRenderObject(str, str2, 0, false, null, 0, 0);
    }

    @Deprecated
    public static long[] getRenderObjects(long j, String str) {
        return nativeGetRenderObjects(j, str);
    }

    @Deprecated
    public static void enableRenderObject(long j, RenderPass renderPass, boolean z) {
        nativeEnableRenderObject(j, renderPass, z);
    }

    public void addCallback(NativeCallback nativeCallback) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeAddCallback(j, nativeCallback);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void removeCallback(NativeCallback nativeCallback) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeRemoveCallback(j, nativeCallback);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void removeCallbacks() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeRemoveCallbacks(j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void touchEvent(int i, float f, float f2) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeTouchEvent(j, i, f, f2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBitmap(Bitmap bitmap, String str) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetBitmap(j, bitmap, str);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void sendMessage(Message message) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSendMessage(j, message);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setFPS(int i) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetFPS(j, i);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void processFrame(double d2) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeProcessFrame(j, d2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public boolean bind(boolean z) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return false;
                }
                return nativeBind(j, z);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public boolean bind() {
        return bind(true);
    }

    public boolean unbind() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return false;
                }
                return nativeUnbind(j);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void onAnimStart(int i, String str) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeOnAnimStart(j, i, str);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void onAnimEnd(int i, String str) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeOnAnimEnd(j, i, str);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setAnimListenedList(String[] strArr) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetAnimListenedList(j, strArr);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setRenderThreadName(String str) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetRenderThreadName(j, str);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void postDraw() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativePostDraw(j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void resetScene() {
        synchronized (this.mLock) {
            try {
                this.mScene.removeAllComponents();
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeResetScene(j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void bindScene() {
        synchronized (this.mLock) {
            this.mScene.bind();
        }
    }

    public boolean isSceneInBinding() {
        boolean inBinding;
        synchronized (this.mLock) {
            inBinding = this.mScene.inBinding();
        }
        return inBinding;
    }

    public void unbindScene() {
        synchronized (this.mLock) {
            this.mScene.unbind();
        }
    }

    public long createRenderer(int i) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateRenderer(j, i, false);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createRenderer(int i, boolean z) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateRenderer(j, i, z);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createMaterial() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateMaterial(j);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createPass(String str, String str2, boolean z, int i, RenderStateInfo renderStateInfo) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreatePass(j, str, str2, z, i, renderStateInfo);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createMesh(ByteBuffer byteBuffer) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateMesh(j, byteBuffer);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createRenderTexture(TexCreateInfo[] texCreateInfoArr) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateRenderTexture(j, texCreateInfoArr);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createRenderTexture(int i, int i2) {
        TexCreateInfo[] texCreateInfoArr = {new TexCreateInfo()};
        texCreateInfoArr[0].setWidth(i);
        texCreateInfoArr[0].setHeight(i2);
        return createRenderTexture(texCreateInfoArr);
    }

    public long createTexture1(TexCreateInfo texCreateInfo) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateTexture1(j, texCreateInfo);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createTransform() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateTransform(j, null);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createTransform(float[] fArr) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateTransform(j, fArr);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createPostProcessor() {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreatePostProcessor(j);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createSurfaceRenderTexture(Surface surface) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return 0L;
                }
                return nativeCreateWindowSurface(j, surface);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setMaterial(NativeRenderer nativeRenderer, Material material) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetMaterial(j, nativeRenderer, material);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void addPass(Material material, Pass pass) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeAddPass(j, material, pass);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setMesh(NativeRenderer nativeRenderer, Mesh mesh) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetMesh(j, nativeRenderer, mesh);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setRenderTexture(Pass pass, RenderTexture renderTexture) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetRenderTexture(j, pass, renderTexture);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setProperty(Material material, int i, String str, Object[] objArr) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetProperty(j, material, i, str, objArr);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @SafeVarargs
    public final <T> void javaSetProperty(Material material, int i, String str, T... tArr) {
        setProperty(material, i, str, tArr);
    }

    public void releaseObject(long j) {
        synchronized (this.mLock) {
            try {
                long j2 = this.mNativeHandle;
                if (j2 != 0 && j != 0) {
                    nativeReleaseObject(j2, j);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void postTask(ITask iTask, TaskOptions taskOptions) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && iTask != null) {
                    nativePostTask(j, iTask, taskOptions);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public long createParticleEmitter(String str) {
        return nativeCreateEmitter(this.mNativeHandle, str);
    }

    public long createParticleEffect(String str) {
        return nativeCreateEffect(this.mNativeHandle, str);
    }

    public void setSceneOutputRtSize(int i, int i2) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0) {
                    nativeSetSceneOutputRtSize(j, i, i2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public int loadEffect(String str, Boolean bool) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return -1;
                }
                return nativeLoadEffect(j, str, bool.booleanValue());
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public int unloadEffect(int i) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return -1;
                }
                return nativeUnloadEffect(j, i);
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.Event.EventCenter.Listener
    public void onEventReceived(Event event) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativePostEvent(j, event);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
