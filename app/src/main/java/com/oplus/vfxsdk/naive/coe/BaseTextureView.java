package com.oplus.vfxsdk.naive.coe;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.SurfaceTexture;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Trace;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Surface;
import android.view.TextureView;
import com.oplus.vfxsdk.common.AssetsLoad;
import com.oplus.vfxsdk.common.perf.EngineStat;
import com.oplus.vfxsdk.naive.R$attr;
import com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener;
import com.oplus.vfxsdk.naive.coe.engine.BaseRenderer;
import com.oplus.vfxsdk.naive.coe.engine.NativeEngine;
import com.oplus.vfxsdk.naive.coe.engine.NativeStatUtil;
import com.oplus.vfxsdk.naive.coe.engine.RenderPass;
import com.oplus.vfxsdk.naive.coe.engine.TexCreateInfo;
import com.oplus.vfxsdk.naive.coe.engine.Texture;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import kotlin.Deprecated;
import kotlin.ReplaceWith;
import kotlin.Unit;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

/* loaded from: classes4.dex */
public abstract class BaseTextureView extends TextureView implements TextureView.SurfaceTextureListener, Application.ActivityLifecycleCallbacks {
    public static final Companion Companion = new Companion(null);
    public static final String TAG = "VFX:BaseTextureView";
    private boolean _autoGC;
    private int _caps;
    private BaseRenderer _renderer;
    private ICOEEngineListener coeEngineListener;
    private NativeEngine engine;
    private boolean isPlaying;
    private ArrayList<BaseRenderer> layers;
    private final Handler mainHandler;
    private PowerManager powerManager;
    private BroadcastReceiver screenStateReceiver;
    private Surface surface;
    private int surfaceHeight;
    private int surfaceHeightLimit;
    private double surfaceSizeRadio;
    private SurfaceTexture surfaceTex;
    private int surfaceWidth;
    private int surfaceWidthLimit;
    private long textureViewInitTime;

    public String[] getFeatures() {
        return null;
    }

    public abstract void initRenderer();

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityCreated(Activity activity, Bundle bundle) {
        Intrinsics.checkNotNullParameter(activity, "activity");
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityDestroyed(Activity activity) {
        Intrinsics.checkNotNullParameter(activity, "activity");
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityPaused(Activity activity) {
        Intrinsics.checkNotNullParameter(activity, "activity");
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
        Intrinsics.checkNotNullParameter(activity, "activity");
        Intrinsics.checkNotNullParameter(outState, "outState");
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityStarted(Activity activity) {
        Intrinsics.checkNotNullParameter(activity, "activity");
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityStopped(Activity activity) {
        Intrinsics.checkNotNullParameter(activity, "activity");
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {
        Intrinsics.checkNotNullParameter(surface, "surface");
    }

    public final NativeEngine getEngine() {
        return this.engine;
    }

    public final void setEngine(NativeEngine nativeEngine) {
        this.engine = nativeEngine;
    }

    public final Handler getMainHandler() {
        return this.mainHandler;
    }

    public final void setRenderer(BaseRenderer baseRenderer) {
        NativeEngine nativeEngine;
        this._renderer = baseRenderer;
        if (baseRenderer == null || (nativeEngine = this.engine) == null) {
            return;
        }
        nativeEngine.addCallback(baseRenderer);
    }

    public BaseRenderer getRenderer() {
        return this._renderer;
    }

    public final ArrayList<BaseRenderer> getLayers() {
        return this.layers;
    }

    public final void setLayers(ArrayList<BaseRenderer> arrayList) {
        Intrinsics.checkNotNullParameter(arrayList, "<set-?>");
        this.layers = arrayList;
    }

    public final int getSurfaceWidthLimit() {
        return this.surfaceWidthLimit;
    }

    public final void setSurfaceWidthLimit(int i) {
        this.surfaceWidthLimit = i;
    }

    public final int getSurfaceHeightLimit() {
        return this.surfaceHeightLimit;
    }

    public final void setSurfaceHeightLimit(int i) {
        this.surfaceHeightLimit = i;
    }

    public final double getSurfaceSizeRadio() {
        return this.surfaceSizeRadio;
    }

    public final void setSurfaceSizeRadio(double d2) {
        this.surfaceSizeRadio = d2;
    }

    public final int getSurfaceWidth() {
        return this.surfaceWidth;
    }

    public final void setSurfaceWidth(int i) {
        this.surfaceWidth = i;
    }

    public final int getSurfaceHeight() {
        return this.surfaceHeight;
    }

    public final void setSurfaceHeight(int i) {
        this.surfaceHeight = i;
    }

    public final ICOEEngineListener getCoeEngineListener() {
        return this.coeEngineListener;
    }

    public final void setCoeEngineListener(ICOEEngineListener iCOEEngineListener) {
        this.coeEngineListener = iCOEEngineListener;
    }

    public final void setAutoGC(boolean z) {
        this._autoGC = z;
    }

    public final boolean getAutoGC() {
        return this._autoGC;
    }

    public final void setCaps(int i) {
        this._caps = i;
    }

    public final int getCaps() {
        return this._caps;
    }

    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }
    }

    public final void setEngineListener(ICOEEngineListener iCOEEngineListener) {
        this.coeEngineListener = iCOEEngineListener;
        if (this.engine == null || iCOEEngineListener == null) {
            return;
        }
        iCOEEngineListener.onInit();
    }

    public BaseTextureView(Context context) {
        super(context);
        Intrinsics.checkNotNullParameter(context, "context");
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.layers = new ArrayList<>();
        this.surfaceSizeRadio = 1.0d;
        this._autoGC = true;
        init(context);
    }

    public BaseTextureView(Context context, int i) {
        super(context);
        Intrinsics.checkNotNullParameter(context, "context");
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.layers = new ArrayList<>();
        this.surfaceSizeRadio = 1.0d;
        this._autoGC = true;
        setCaps(i);
        init(context);
    }

    public BaseTextureView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        Intrinsics.checkNotNullParameter(context, "context");
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.layers = new ArrayList<>();
        this.surfaceSizeRadio = 1.0d;
        this._autoGC = true;
        setAttrsValues(attributeSet);
        init(context);
    }

    public BaseTextureView(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        Intrinsics.checkNotNullParameter(context, "context");
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.layers = new ArrayList<>();
        this.surfaceSizeRadio = 1.0d;
        this._autoGC = true;
        setAttrsValues(attributeSet);
        init(context);
    }

    private final void setAttrsValues(AttributeSet attributeSet) {
        if (attributeSet == null) {
            Log.d(TAG, "Don't set custom attribute");
            return;
        }
        int attributeCount = attributeSet.getAttributeCount();
        for (int i = 0; i < attributeCount; i++) {
            if (attributeSet.getAttributeNameResource(i) == R$attr.caps) {
                setCaps(attributeSet.getAttributeIntValue(i, 0));
            }
        }
        Log.d(TAG, "config: caps: " + getCaps());
    }

    public final void init(Context context) {
        this.textureViewInitTime = System.currentTimeMillis();
        Trace.beginSection("init");
        Log.d("COE_LOGGER", "VFX:BaseTextureView=>init");
        setSurfaceTextureListener(this);
        setOpaque(false);
        initEngine();
        this.powerManager = (PowerManager) context.getSystemService("power");
        this.screenStateReceiver = new BroadcastReceiver() { // from class: com.oplus.vfxsdk.naive.coe.BaseTextureView$init$1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent != null ? intent.getAction() : null;
                if (action != null) {
                    int hashCode = action.hashCode();
                    if (hashCode == -2128145023) {
                        if (action.equals("android.intent.action.SCREEN_OFF")) {
                            Log.d("COE_LOGGER", "VFX:BaseTextureView=>screen is off");
                            BaseTextureView.this.stop();
                            return;
                        }
                        return;
                    }
                    if (hashCode != -1454123155) {
                        if (hashCode != 823795052 || !action.equals("android.intent.action.USER_PRESENT")) {
                            return;
                        }
                    } else if (!action.equals("android.intent.action.SCREEN_ON")) {
                        return;
                    }
                    Log.d("COE_LOGGER", "VFX:BaseTextureView=>screen is on");
                    BaseTextureView.this.start();
                    BaseTextureView.this.refreshSurface();
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        context.registerReceiver(this.screenStateReceiver, intentFilter);
        if (context instanceof Activity) {
            Log.d("COE_LOGGER", "VFX:BaseTextureView=>registerActivityLifecycleCallbacks");
            ((Activity) context).registerActivityLifecycleCallbacks(this);
        }
        Trace.endSection();
        NativeStatUtil.Companion companion = NativeStatUtil.Companion;
        NativeEngine nativeEngine = this.engine;
        Intrinsics.checkNotNull(nativeEngine);
        EngineStat engineStat = companion.getEngineStat(nativeEngine.getNativeHandle());
        if (engineStat != null) {
            engineStat.setInitViewTime((int) (System.currentTimeMillis() - this.textureViewInitTime));
            engineStat.setViewStartTimestamp(this.textureViewInitTime);
        }
    }

    public void initEngine() {
        synchronized (this) {
            try {
                if (this.engine == null) {
                    Trace.beginSection("initEngine");
                    long currentTimeMillis = System.currentTimeMillis();
                    NativeEngine nativeEngine = new NativeEngine(getCaps());
                    this.engine = nativeEngine;
                    nativeEngine.attachAssetManager(getContext().getAssets());
                    NativeEngine nativeEngine2 = this.engine;
                    if (nativeEngine2 != null) {
                        nativeEngine2.attachClassLoader(getContext().getClassLoader());
                    }
                    String[] features = getFeatures();
                    if (features != null) {
                        NativeEngine nativeEngine3 = this.engine;
                        if (nativeEngine3 != null) {
                            nativeEngine3.initEngine(features);
                        }
                    } else {
                        NativeEngine nativeEngine4 = this.engine;
                        if (nativeEngine4 != null) {
                            nativeEngine4.initEngine();
                        }
                    }
                    initRenderer();
                    ICOEEngineListener iCOEEngineListener = this.coeEngineListener;
                    if (iCOEEngineListener != null) {
                        iCOEEngineListener.onInit();
                    }
                    Log.d("COE_LOGGER", "VFX:BaseTextureView=>engine init");
                    if (this.surface != null) {
                        NativeEngine nativeEngine5 = this.engine;
                        if (nativeEngine5 != null) {
                            nativeEngine5.setViewport(this.surfaceWidth, this.surfaceHeight);
                        }
                        NativeEngine nativeEngine6 = this.engine;
                        if (nativeEngine6 != null) {
                            nativeEngine6.setSurface(this.surface);
                        }
                        ArrayList<BaseRenderer> arrayList = this.layers;
                        int size = arrayList.size();
                        int i = 0;
                        while (i < size) {
                            BaseRenderer baseRenderer = arrayList.get(i);
                            i++;
                            baseRenderer.onSizeChanged(this.surfaceWidth, this.surfaceHeight, getWidth(), getHeight());
                        }
                    }
                    long currentTimeMillis2 = System.currentTimeMillis();
                    NativeStatUtil.Companion companion = NativeStatUtil.Companion;
                    NativeEngine nativeEngine7 = this.engine;
                    Intrinsics.checkNotNull(nativeEngine7);
                    EngineStat engineStat = companion.getEngineStat(nativeEngine7.getNativeHandle());
                    if (engineStat != null) {
                        NativeEngine nativeEngine8 = this.engine;
                        Intrinsics.checkNotNull(nativeEngine8);
                        engineStat.setEngineHandle(nativeEngine8.getNativeHandle());
                        engineStat.setInitEngineTime((int) (currentTimeMillis2 - currentTimeMillis));
                    }
                    Trace.endSection();
                }
                Unit unit = Unit.INSTANCE;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int i, int i2) {
        Intrinsics.checkNotNullParameter(surfaceTexture, "surfaceTexture");
        Log.d("COE_LOGGER", "VFX:BaseTextureView=>onSurfaceTextureAvailable");
        this.surfaceWidthLimit = i;
        this.surfaceHeightLimit = i2;
        this.surfaceTex = surfaceTexture;
        double d2 = this.surfaceSizeRadio;
        int i3 = (int) (i * d2);
        this.surfaceWidth = i3;
        int i4 = (int) (i2 * d2);
        this.surfaceHeight = i4;
        surfaceTexture.setDefaultBufferSize(i3, i4);
        this.surface = new Surface(surfaceTexture);
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            nativeEngine.setViewport(this.surfaceWidth, this.surfaceHeight);
        }
        NativeEngine nativeEngine2 = this.engine;
        if (nativeEngine2 != null) {
            nativeEngine2.setSurface(this.surface);
        }
        NativeEngine nativeEngine3 = this.engine;
        if (nativeEngine3 != null) {
            nativeEngine3.setScreenSize(i, i2);
        }
        NativeStatUtil.Companion companion = NativeStatUtil.Companion;
        NativeEngine nativeEngine4 = this.engine;
        Intrinsics.checkNotNull(nativeEngine4);
        EngineStat engineStat = companion.getEngineStat(nativeEngine4.getNativeHandle());
        if (engineStat != null) {
            engineStat.setSurfaceAvailableTime((int) (System.currentTimeMillis() - this.textureViewInitTime));
        }
        ArrayList<BaseRenderer> arrayList = this.layers;
        int size = arrayList.size();
        int i5 = 0;
        while (i5 < size) {
            BaseRenderer baseRenderer = arrayList.get(i5);
            i5++;
            baseRenderer.onSizeChanged(this.surfaceWidth, this.surfaceHeight, getWidth(), getHeight());
        }
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i2) {
        Intrinsics.checkNotNullParameter(surfaceTexture, "surfaceTexture");
        Log.d("COE_LOGGER", "VFX:BaseTextureView=>onSurfaceTextureSizeChanged");
        if (this.surfaceWidthLimit == i && this.surfaceHeightLimit == i2) {
            return;
        }
        this.surfaceWidthLimit = i;
        this.surfaceHeightLimit = i2;
        double d2 = this.surfaceSizeRadio;
        int i3 = (int) (i * d2);
        this.surfaceWidth = i3;
        int i4 = (int) (i2 * d2);
        this.surfaceHeight = i4;
        surfaceTexture.setDefaultBufferSize(i3, i4);
        this.surface = new Surface(surfaceTexture);
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            nativeEngine.setViewport(this.surfaceWidth, this.surfaceHeight);
        }
        NativeEngine nativeEngine2 = this.engine;
        if (nativeEngine2 != null) {
            nativeEngine2.setSurface(this.surface);
        }
        NativeEngine nativeEngine3 = this.engine;
        if (nativeEngine3 != null) {
            nativeEngine3.setScreenSize(i, i2);
        }
        ICOEEngineListener iCOEEngineListener = this.coeEngineListener;
        if (iCOEEngineListener != null) {
            iCOEEngineListener.onSurfaceChange();
        }
        ArrayList<BaseRenderer> arrayList = this.layers;
        int size = arrayList.size();
        int i5 = 0;
        while (i5 < size) {
            BaseRenderer baseRenderer = arrayList.get(i5);
            i5++;
            baseRenderer.onSizeChanged(this.surfaceWidth, this.surfaceHeight, getWidth(), getHeight());
        }
    }

    @Override // android.view.TextureView.SurfaceTextureListener
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        Intrinsics.checkNotNullParameter(surface, "surface");
        Log.d("COE_LOGGER", "VFX:BaseTextureView=>onSurfaceTextureDestroyed");
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            nativeEngine.setSurface(null);
        }
        Surface surface2 = this.surface;
        if (surface2 != null) {
            surface2.release();
        }
        this.surface = null;
        SurfaceTexture surfaceTexture = this.surfaceTex;
        if (surfaceTexture != null) {
            surfaceTexture.release();
        }
        this.surfaceTex = null;
        return true;
    }

    @Override // android.view.View
    public void onDetachedFromWindow() {
        Log.d("COE_LOGGER", "VFX:BaseTextureView=>onDetachedFromWindow");
        super.onDetachedFromWindow();
        if (getAutoGC()) {
            Log.d("COE_LOGGER", "VFX:BaseTextureView=>onDetachedFromWindow, do auto destroy");
            onDestroy();
        }
    }

    public void onDestroy() {
        releaseEngine();
        try {
            getContext().unregisterReceiver(this.screenStateReceiver);
        } catch (Exception e) {
            Log.d("COE_LOGGER", "VFX:BaseTextureView=>unregisterReceiver error: " + e);
        }
        try {
            if (getContext() instanceof Activity) {
                Log.d("COE_LOGGER", "VFX:BaseTextureView=>unregisterActivityLifecycleCallbacks");
                Context context = getContext();
                Activity activity = context instanceof Activity ? (Activity) context : null;
                if (activity != null) {
                    activity.unregisterActivityLifecycleCallbacks(this);
                }
            }
        } catch (Exception e2) {
            Log.d("COE_LOGGER", "VFX:BaseTextureView=>unregisterActivityLifecycleCallbacks error: " + e2);
        }
    }

    public Integer releaseEngine() {
        Integer num;
        synchronized (this) {
            try {
                num = null;
                if (this.engine != null) {
                    long currentTimeMillis = System.currentTimeMillis();
                    ArrayList<BaseRenderer> arrayList = this.layers;
                    int size = arrayList.size();
                    int i = 0;
                    while (i < size) {
                        BaseRenderer baseRenderer = arrayList.get(i);
                        i++;
                        baseRenderer.onDestroy();
                    }
                    this.layers.clear();
                    NativeEngine nativeEngine = this.engine;
                    if (nativeEngine != null) {
                        nativeEngine.destroyEngine();
                    }
                    NativeStatUtil.Companion companion = NativeStatUtil.Companion;
                    NativeEngine nativeEngine2 = this.engine;
                    Intrinsics.checkNotNull(nativeEngine2);
                    EngineStat engineStat = companion.getEngineStat(nativeEngine2.getNativeHandle());
                    if (engineStat != null) {
                        engineStat.setDestroyEngineTime((int) (System.currentTimeMillis() - currentTimeMillis));
                    }
                    this.engine = null;
                    ICOEEngineListener iCOEEngineListener = this.coeEngineListener;
                    if (iCOEEngineListener != null) {
                        iCOEEngineListener.onDestroyed();
                    }
                    this.coeEngineListener = null;
                    num = Integer.valueOf(Log.d("COE_LOGGER", "VFX:BaseTextureView=>engine destroyed"));
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return num;
    }

    public final boolean isPlaying() {
        return this.engine != null && this.isPlaying;
    }

    public final Unit start() {
        Unit unit;
        synchronized (this) {
            long currentTimeMillis = System.currentTimeMillis();
            NativeEngine nativeEngine = this.engine;
            unit = null;
            if (nativeEngine != null) {
                nativeEngine.startEngine();
                this.isPlaying = true;
                EngineStat engineStat = NativeStatUtil.Companion.getEngineStat(nativeEngine.getNativeHandle());
                if (engineStat != null) {
                    engineStat.setStartEngineTime((int) (System.currentTimeMillis() - currentTimeMillis));
                    unit = Unit.INSTANCE;
                }
            }
        }
        return unit;
    }

    public final Unit stop() {
        Unit unit;
        synchronized (this) {
            long currentTimeMillis = System.currentTimeMillis();
            NativeEngine nativeEngine = this.engine;
            unit = null;
            if (nativeEngine != null) {
                nativeEngine.stopEngine();
                this.isPlaying = false;
                EngineStat engineStat = NativeStatUtil.Companion.getEngineStat(nativeEngine.getNativeHandle());
                if (engineStat != null) {
                    engineStat.setStopEngineTime((int) (System.currentTimeMillis() - currentTimeMillis));
                    unit = Unit.INSTANCE;
                }
            }
        }
        return unit;
    }

    public static /* synthetic */ RenderPass createRenderPass$default(BaseTextureView baseTextureView, String str, String str2, int i, boolean z, int i2, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: createRenderPass");
        }
        if ((i2 & 8) != 0) {
            z = false;
        }
        return baseTextureView.createRenderPass(str, str2, i, z);
    }

    @Deprecated(message = "CreateRenderPass is deprecated, use NativeEngine.createPass instead", replaceWith = @ReplaceWith(expression = "NativeEngine.createPass()", imports = {""}))
    public final RenderPass createRenderPass(String vertexFilePath, String fragmentFilePath, int i, boolean z) {
        Intrinsics.checkNotNullParameter(vertexFilePath, "vertexFilePath");
        Intrinsics.checkNotNullParameter(fragmentFilePath, "fragmentFilePath");
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            return new RenderPass(nativeEngine.getNativeHandle(), vertexFilePath, fragmentFilePath, i, z);
        }
        return null;
    }

    public static /* synthetic */ RenderPass createRenderPass$default(BaseTextureView baseTextureView, String str, String str2, ByteBuffer byteBuffer, int i, boolean z, int i2, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: createRenderPass");
        }
        if ((i2 & 16) != 0) {
            z = false;
        }
        return baseTextureView.createRenderPass(str, str2, byteBuffer, i, z);
    }

    @Deprecated(message = "CreateRenderPass is deprecated, use NativeEngine.createPass instead", replaceWith = @ReplaceWith(expression = "NativeEngine.createPass()", imports = {""}))
    public final RenderPass createRenderPass(String vertexFilePath, String fragmentFilePath, ByteBuffer mesh, int i, boolean z) {
        Intrinsics.checkNotNullParameter(vertexFilePath, "vertexFilePath");
        Intrinsics.checkNotNullParameter(fragmentFilePath, "fragmentFilePath");
        Intrinsics.checkNotNullParameter(mesh, "mesh");
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            return new RenderPass(nativeEngine.getNativeHandle(), vertexFilePath, fragmentFilePath, i, z, mesh);
        }
        return null;
    }

    public static /* synthetic */ Texture createTexture$default(BaseTextureView baseTextureView, String str, boolean z, TexCreateInfo.WrapMode wrapMode, TexCreateInfo.FilterMode filterMode, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: createTexture");
        }
        if ((i & 2) != 0) {
            z = false;
        }
        if ((i & 4) != 0) {
            wrapMode = TexCreateInfo.WrapMode.REPEAT;
        }
        if ((i & 8) != 0) {
            filterMode = TexCreateInfo.FilterMode.NEAREST;
        }
        return baseTextureView.createTexture(str, z, wrapMode, filterMode);
    }

    /* JADX WARN: Code restructure failed: missing block: B:10:0x006e, code lost:
    
        if (r8.equals(".png") != false) goto L18;
     */
    /* JADX WARN: Code restructure failed: missing block: B:12:0x0077, code lost:
    
        if (r8.equals(".jpg") == false) goto L19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:4:0x0046, code lost:
    
        if (r8.equals(".webp") == false) goto L19;
     */
    /* JADX WARN: Code restructure failed: missing block: B:5:0x007a, code lost:
    
        r8 = com.oplus.vfxsdk.common.AssetsLoad.Companion;
        r9 = getContext();
        kotlin.jvm.internal.Intrinsics.checkNotNullExpressionValue(r9, "getContext(...)");
        r0.setBitmap(r8.loadBitmap(r9, r8));
     */
    @Deprecated(message = "createTexture is deprecated, use NativeEngine.createTexture instead", replaceWith = @ReplaceWith(expression = "NativeEngine.createTexture()", imports = {""}))
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final Texture createTexture(String fileName, boolean z, TexCreateInfo.WrapMode wrapMode, TexCreateInfo.FilterMode filterMode) {
        Intrinsics.checkNotNullParameter(fileName, "fileName");
        Intrinsics.checkNotNullParameter(wrapMode, "wrapMode");
        Intrinsics.checkNotNullParameter(filterMode, "filterMode");
        TexCreateInfo texCreateInfo = new TexCreateInfo();
        texCreateInfo.setTexturePath(fileName);
        texCreateInfo.setFlipY(z);
        texCreateInfo.setWrapMode(wrapMode);
        texCreateInfo.setFilterMode(filterMode);
        String substring = fileName.substring(fileName.lastIndexOf("."));
        Intrinsics.checkNotNullExpressionValue(substring, "this as java.lang.String).substring(startIndex)");
        switch (substring.hashCode()) {
            case 1475827:
                break;
            case 1481531:
                break;
            case 45485903:
                if (substring.equals(".astc")) {
                    texCreateInfo.setPixelFormat(TexCreateInfo.PixelFormat.ASTC_6x6_LDR);
                    AssetsLoad.Companion companion = AssetsLoad.Companion;
                    Context context = getContext();
                    Intrinsics.checkNotNullExpressionValue(context, "getContext(...)");
                    texCreateInfo.setRawBuffer(companion.readAssetToByteBuffer(context, fileName));
                    break;
                }
                break;
            case 46127306:
                break;
        }
        return createTexture(texCreateInfo);
    }

    public final Texture createTexture(TexCreateInfo createInfo) {
        Intrinsics.checkNotNullParameter(createInfo, "createInfo");
        synchronized (this) {
            NativeEngine nativeEngine = this.engine;
            if (nativeEngine == null) {
                return null;
            }
            return new Texture(nativeEngine, createInfo);
        }
    }

    public final Unit setFPS(int i) {
        Unit unit;
        synchronized (this) {
            NativeEngine nativeEngine = this.engine;
            if (nativeEngine != null) {
                nativeEngine.setFPS(i);
                unit = Unit.INSTANCE;
            } else {
                unit = null;
            }
        }
        return unit;
    }

    public final void setSurfaceRatio(double d2) {
        this.surfaceSizeRadio = d2;
        SurfaceTexture surfaceTexture = this.surfaceTex;
        if (surfaceTexture != null) {
            int i = (int) (this.surfaceWidthLimit * d2);
            this.surfaceWidth = i;
            int i2 = (int) (this.surfaceHeightLimit * d2);
            this.surfaceHeight = i2;
            if (surfaceTexture != null) {
                surfaceTexture.setDefaultBufferSize(i, i2);
            }
            this.surface = new Surface(this.surfaceTex);
            NativeEngine nativeEngine = this.engine;
            if (nativeEngine != null) {
                nativeEngine.setViewport(this.surfaceWidth, this.surfaceHeight);
            }
            NativeEngine nativeEngine2 = this.engine;
            if (nativeEngine2 != null) {
                nativeEngine2.setSurface(this.surface);
            }
            ArrayList<BaseRenderer> arrayList = this.layers;
            int size = arrayList.size();
            int i3 = 0;
            while (i3 < size) {
                BaseRenderer baseRenderer = arrayList.get(i3);
                i3++;
                baseRenderer.onSizeChanged(this.surfaceWidth, this.surfaceHeight, getWidth(), getHeight());
            }
        }
    }

    public final void refreshSurface() {
        SurfaceTexture surfaceTexture = this.surfaceTex;
        if (surfaceTexture == null || surfaceTexture == null) {
            return;
        }
        surfaceTexture.setDefaultBufferSize(this.surfaceWidth, this.surfaceHeight);
    }

    @Override // android.app.Application.ActivityLifecycleCallbacks
    public void onActivityResumed(Activity activity) {
        Intrinsics.checkNotNullParameter(activity, "activity");
        this.mainHandler.postDelayed(new Runnable() { // from class: com.oplus.vfxsdk.naive.coe.BaseTextureView$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                BaseTextureView.onActivityResumed$lambda$25(BaseTextureView.this);
            }
        }, 16L);
    }

    public static final void onActivityResumed$lambda$25(BaseTextureView this$0) {
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        this$0.refreshSurface();
    }
}
