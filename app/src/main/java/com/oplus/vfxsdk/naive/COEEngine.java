package com.oplus.vfxsdk.naive;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

import android.content.Context;
import android.os.Trace;
import android.util.Log;
import android.view.Surface;
import com.oplus.vfxsdk.common.AnimLine;
import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.AnimatorValue;
import com.oplus.vfxsdk.common.COEExpressions;
import com.oplus.vfxsdk.common.COEMiniData;
import com.oplus.vfxsdk.common.COEParse;
import com.oplus.vfxsdk.common.ChannelData;
import com.oplus.vfxsdk.common.ExprExtra;
import com.oplus.vfxsdk.common.RenderUpdateListener;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import com.oplus.vfxsdk.naive.coe.api.IAnimListener;
import com.oplus.vfxsdk.naive.coe.api.ICOEEngine;
import com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener;
import com.oplus.vfxsdk.naive.coe.engine.BaseRenderer;
import com.oplus.vfxsdk.naive.coe.engine.Event.Event;
import com.oplus.vfxsdk.naive.coe.engine.Event.EventCenter;
import com.oplus.vfxsdk.naive.coe.engine.NativeCallback;
import com.oplus.vfxsdk.naive.coe.engine.NativeEngine;
import com.oplus.vfxsdk.naive.coe.model.COEOptions;
import com.oplus.vfxsdk.naive.parse.AnimatorNative;
import com.oplus.vfxsdk.naive.parse.COEAnimator;
import com.oplus.vfxsdk.naive.parse.LinkProxyImpl;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.io.ByteStreamsKt;
import kotlin.io.CloseableKt;
import kotlin.io.FilesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.text.Charsets;

/* loaded from: classes.dex */
public class COEEngine implements ICOEEngine {
    public static final Companion Companion = new Companion(null);
    public ICOEEngineListener coeEngineListener;
    public COEMiniData coeMiniData;
    public final Context context;
    public NativeEngine engine;
    public ArrayList engineListenerList;
    public Map exprExtraMap;
    public COEExpressions expression;
    public final Object expressionLock;
    public final COEAnimator globalAnimators;
    public final NativeCallback internalCoeEngineCallback;
    public ICOEEngineListener internalCoeEngineListener;
    public final EventCenter.Listener internalEventCenterListener;
    public boolean isPlaying;
    public ArrayList layers;
    public final String mainSceneId;
    public final Map notifiers;
    public final COEOptions options;
    public final List<Pair> pendingExprUpdates;
    public final ConcurrentLinkedQueue pendingParameters;
    public final HashMap playerMap;
    public final ArrayList playingAnim;
    public final HashMap pluginImplMap;
    public final RenderUpdateListener renderUpdateListener;
    public ArrayList sceneIdList;
    public Surface surface;
    public int surfaceHeight;
    public final HashMap surfaceTextureMaps;
    public int surfaceWidth;
    public final ArrayList updateListenerArray;

    public String[] getFeatures() {
        return null;
    }

    public final void handleExtraExprEvent() {
    }

    public final void initRenderer() {
    }

    /* JADX WARN: Type inference failed for: r2v16, types: [com.oplus.vfxsdk.naive.COEEngine$internalCoeEngineCallback$1] */
    /* JADX WARN: Type inference failed for: r2v17, types: [com.oplus.vfxsdk.naive.COEEngine$internalEventCenterListener$1] */
    public COEEngine(Context context, COEOptions options) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(options, "options");
        this.context = context;
        this.options = options;
        this.layers = new ArrayList();
        this.pendingExprUpdates = new ArrayList<Pair>();
        this.expressionLock = new Object();
        this.pluginImplMap = new HashMap();
        this.playerMap = new HashMap();
        this.surfaceTextureMaps = new HashMap();
        this.globalAnimators = new COEAnimator();
        this.notifiers = new LinkedHashMap();
        this.playingAnim = new ArrayList();
        this.sceneIdList = new ArrayList();
        this.exprExtraMap = new LinkedHashMap();
        this.mainSceneId = "MainScene";
        this.engineListenerList = new ArrayList();
        this.internalCoeEngineListener = new ICOEEngineListener() { // from class: com.oplus.vfxsdk.naive.COEEngine$internalCoeEngineListener$1
            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onInit() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onInit();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onInit();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onLoaded() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onLoaded();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onLoaded();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onStart() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onStart();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onStart();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onRenderStart() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onRenderStart();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onRenderStart();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onSurfaceChange() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onSurfaceChange();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onSurfaceChange();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onRenderQuit() {
                ArrayList arrayList;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onRenderQuit();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onRenderQuit();
                }
            }

            @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener
            public void onDestroyed() {
                ArrayList arrayList;
                ArrayList arrayList2;
                Map map;
                ICOEEngineListener coeEngineListener = COEEngine.this.getCoeEngineListener();
                if (coeEngineListener != null) {
                    coeEngineListener.onDestroyed();
                }
                arrayList = COEEngine.this.engineListenerList;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    ((ICOEEngineListener) obj).onDestroyed();
                }
                arrayList2 = COEEngine.this.engineListenerList;
                arrayList2.clear();
                map = COEEngine.this.notifiers;
                map.clear();
            }
        };
        this.renderUpdateListener = new RenderUpdateListener(new Function0() { // from class: com.oplus.vfxsdk.naive.COEEngine$renderUpdateListener$1

            @Override // kotlin.jvm.functions.Function0
            public /* bridge */ /* synthetic */ Object invoke() {
                m895invoke();
                return Unit.INSTANCE;
            }

            /* renamed from: invoke, reason: collision with other method in class */
            public final void m895invoke() {
                ArrayList layers = COEEngine.this.getLayers();
                int size = layers.size();
                int i = 0;
                while (i < size) {
                    Object obj = layers.get(i);
                    i++;
                    ((BaseRenderer) obj).flush();
                }
            }
        });
        this.internalCoeEngineCallback = new NativeCallback() { // from class: com.oplus.vfxsdk.naive.COEEngine$internalCoeEngineCallback$1
            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public int getID() {
                return 0;
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onAnimEnd(String str) {
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onAnimStart(String str) {
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onAnimUpdate(String str, double d2, float... value) {
                Intrinsics.checkNotNullParameter(value, "value");
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onEvent(Event event) {
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onStart() {
                ICOEEngineListener iCOEEngineListener;
                iCOEEngineListener = COEEngine.this.internalCoeEngineListener;
                iCOEEngineListener.onStart();
            }

            @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
            public void onUpdate(double d2) {
                ArrayList arrayList;
                Trace.beginSection("onUpdate");
                arrayList = COEEngine.this.updateListenerArray;
                Iterator it = arrayList.iterator();
                while (it.hasNext()) {
                    ((NativeCallback) it.next()).onUpdate(d2);
                }
                Trace.endSection();
                COEEngine.this.flushParamEventBatch();
            }
        };
        this.internalEventCenterListener = new EventCenter.Listener() { // from class: com.oplus.vfxsdk.naive.COEEngine$internalEventCenterListener$1
            @Override // com.oplus.vfxsdk.naive.coe.engine.Event.EventCenter.Listener
            public void onEventReceived(Event event) {
                Object obj;
                COEExpressions cOEExpressions;
                COEExpressions cOEExpressions2;
                COEExpressions cOEExpressions3;
                List list;
                Intrinsics.checkNotNullParameter(event, "event");
                if (event.getType() != 10002 || event.getArgsCount() <= 0) {
                    if (event.getType() == 10003 && event.getArgsCount() > 0 && Intrinsics.areEqual((String) event.getArg(0, String.class), "defineExpr")) {
                        String str = (String) event.getArg(1, String.class);
                        Object arg = event.getArg(2);
                        obj = COEEngine.this.expressionLock;
                        COEEngine cOEEngine = COEEngine.this;
                        synchronized (obj) {
                            cOEExpressions = cOEEngine.expression;
                            if (cOEExpressions == null) {
                                list = cOEEngine.pendingExprUpdates;
                                list.add(TuplesKt.to(str, arg));
                                return;
                            }
                            COEExpressions cOEExpressions4 = null;
                            if (arg instanceof Float) {
                                cOEExpressions3 = cOEEngine.expression;
                                if (cOEExpressions3 == null) {
                                    Intrinsics.throwUninitializedPropertyAccessException("expression");
                                } else {
                                    cOEExpressions4 = cOEExpressions3;
                                }
                                Intrinsics.checkNotNull(str);
                                cOEExpressions4.define(str, ((Number) arg).floatValue());
                            } else if (arg instanceof String) {
                                cOEExpressions2 = cOEEngine.expression;
                                if (cOEExpressions2 == null) {
                                    Intrinsics.throwUninitializedPropertyAccessException("expression");
                                } else {
                                    cOEExpressions4 = cOEExpressions2;
                                }
                                Intrinsics.checkNotNull(str);
                                cOEExpressions4.define(str, (String) arg);
                            }
                            Unit unit = Unit.INSTANCE;
                            return;
                        }
                    }
                    return;
                }
                String str2 = (String) event.getArg(0, String.class);
                if (str2 != null) {
                    switch (str2.hashCode()) {
                        case -1650122124:
                            if (str2.equals("setAnimSpeed")) {
                                COEEngine cOEEngine2 = COEEngine.this;
                                Object arg2 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg2, "getArg(...)");
                                Object arg3 = event.getArg(2, Float.TYPE);
                                Intrinsics.checkNotNullExpressionValue(arg3, "getArg(...)");
                                cOEEngine2.setAnimSpeed((String) arg2, ((Number) arg3).floatValue());
                                return;
                            }
                            return;
                        case -1069402825:
                            if (str2.equals("seekAnimToEnd")) {
                                COEEngine cOEEngine3 = COEEngine.this;
                                Object arg4 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg4, "getArg(...)");
                                cOEEngine3.seekAnimToEnd((String) arg4);
                                return;
                            }
                            return;
                        case -918975228:
                            if (str2.equals("seekAnimTo")) {
                                COEEngine cOEEngine4 = COEEngine.this;
                                Object arg5 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg5, "getArg(...)");
                                cOEEngine4.seekAnimTo((String) arg5, ((Number) event.getArg(2, Float.TYPE)).floatValue());
                                return;
                            }
                            return;
                        case -535838917:
                            if (str2.equals("loadPrefabAnim")) {
                                String str3 = (String) event.getArg(1, String.class);
                                String str4 = (String) event.getArg(2, String.class);
                                Boolean bool = (Boolean) event.getArg(3, Boolean.TYPE);
                                COEEngine cOEEngine5 = COEEngine.this;
                                Intrinsics.checkNotNull(str3);
                                Intrinsics.checkNotNull(str4);
                                Intrinsics.checkNotNull(bool);
                                try {
                                    cOEEngine5.loadPrefabAnim(str3, str4, bool.booleanValue());
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                return;
                            }
                            return;
                        case 803091648:
                            if (str2.equals("restartAnim")) {
                                COEEngine cOEEngine6 = COEEngine.this;
                                Object arg6 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg6, "getArg(...)");
                                cOEEngine6.restartAnim((String) arg6);
                                return;
                            }
                            return;
                        case 828862759:
                            if (str2.equals("pauseAnim")) {
                                COEEngine cOEEngine7 = COEEngine.this;
                                Object arg7 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg7, "getArg(...)");
                                cOEEngine7.pauseAnim((String) arg7);
                                return;
                            }
                            return;
                        case 1062128832:
                            if (str2.equals("playAnimTo")) {
                                COEEngine cOEEngine8 = COEEngine.this;
                                Object arg8 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg8, "getArg(...)");
                                Object arg9 = event.getArg(2, Float.TYPE);
                                Intrinsics.checkNotNullExpressionValue(arg9, "getArg(...)");
                                cOEEngine8.playAnimTo((String) arg8, ((Number) arg9).floatValue());
                                return;
                            }
                            return;
                        case 1193516502:
                            if (str2.equals("setAnimMode")) {
                                Integer num = (Integer) event.getArg(2, Integer.TYPE);
                                if (num != null && num.intValue() == 0) {
                                    COEEngine cOEEngine9 = COEEngine.this;
                                    Object arg10 = event.getArg(1, String.class);
                                    Intrinsics.checkNotNullExpressionValue(arg10, "getArg(...)");
                                    cOEEngine9.setAnimMode((String) arg10, Animator.AnimMode.LOOP);
                                    return;
                                }
                                if (num != null && num.intValue() == 1) {
                                    COEEngine cOEEngine10 = COEEngine.this;
                                    Object arg11 = event.getArg(1, String.class);
                                    Intrinsics.checkNotNullExpressionValue(arg11, "getArg(...)");
                                    cOEEngine10.setAnimMode((String) arg11, Animator.AnimMode.REVERSE_LOOP);
                                    return;
                                }
                                if (num != null && num.intValue() == 2) {
                                    COEEngine cOEEngine11 = COEEngine.this;
                                    Object arg12 = event.getArg(1, String.class);
                                    Intrinsics.checkNotNullExpressionValue(arg12, "getArg(...)");
                                    cOEEngine11.setAnimMode((String) arg12, Animator.AnimMode.ONCE);
                                    return;
                                }
                                return;
                            }
                            return;
                        case 1261061730:
                            if (str2.equals("copyAnimLinkNode")) {
                                String str5 = (String) event.getArg(1, String.class);
                                String str6 = (String) event.getArg(2, String.class);
                                COEEngine cOEEngine12 = COEEngine.this;
                                Intrinsics.checkNotNull(str5);
                                Intrinsics.checkNotNull(str6);
                                cOEEngine12.copyAnimLinkNode(str5, str6);
                                return;
                            }
                            return;
                        case 1714253107:
                            if (str2.equals("stopAnim")) {
                                COEEngine cOEEngine13 = COEEngine.this;
                                Object arg13 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg13, "getArg(...)");
                                cOEEngine13.stopAnim((String) arg13);
                                return;
                            }
                            return;
                        case 1878198117:
                            if (str2.equals("playAnim")) {
                                COEEngine cOEEngine14 = COEEngine.this;
                                Object arg14 = event.getArg(1, String.class);
                                Intrinsics.checkNotNullExpressionValue(arg14, "getArg(...)");
                                cOEEngine14.playAnim((String) arg14);
                                return;
                            }
                            return;
                        case 2097471728:
                            if (str2.equals("stopAllAnim")) {
                                COEEngine.this.stopAllAnim();
                                return;
                            }
                            return;
                        default:
                            return;
                    }
                }
            }
        };
        init();
        this.updateListenerArray = new ArrayList();
        this.pendingParameters = new ConcurrentLinkedQueue();
    }

    public static final /* synthetic */ IAnimListener access$getAnimListener$p(COEEngine cOEEngine) {
        cOEEngine.getClass();
        return null;
    }

    public final NativeEngine getEngine() {
        NativeEngine nativeEngine = this.engine;
        if (nativeEngine != null) {
            return nativeEngine;
        }
        Intrinsics.throwUninitializedPropertyAccessException("engine");
        return null;
    }

    public final void setEngine(NativeEngine nativeEngine) {
        Intrinsics.checkNotNullParameter(nativeEngine, "<set-?>");
        this.engine = nativeEngine;
    }

    public final ArrayList getLayers() {
        return this.layers;
    }

    public final ICOEEngineListener getCoeEngineListener() {
        return this.coeEngineListener;
    }

    /* loaded from: classes.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }
    }

    public void setEngineListener(ICOEEngineListener listener) {
        Intrinsics.checkNotNullParameter(listener, "listener");
        this.coeEngineListener = listener;
        getEngine();
        ICOEEngineListener iCOEEngineListener = this.coeEngineListener;
        if (iCOEEngineListener != null) {
            iCOEEngineListener.onInit();
        }
    }

    public void init() {
        initEngine(this.options.getCaps());
    }

    public final void initEngine(int i) {
        setEngine(new NativeEngine(i));
        String renderThreadName = this.options.getRenderThreadName();
        if (renderThreadName != null) {
            getEngine().setRenderThreadName(renderThreadName);
        }
        getEngine().attachAssetManager(this.context.getAssets());
        getEngine().setFilesCachePath(this.context.getFilesDir().getAbsolutePath());
        getEngine().attachClassLoader(this.context.getClassLoader());
        String[] features = getFeatures();
        if (features != null) {
            getEngine().initEngine(features);
        } else {
            getEngine().initEngine();
        }
        initRenderer();
        this.internalCoeEngineListener.onInit();
        addCallback(this.internalCoeEngineCallback);
        EventCenter.addListener(this.internalEventCenterListener);
    }

    public void onSurfaceAvailable(Surface surface, int i, int i2, boolean z) {
        Intrinsics.checkNotNullParameter(surface, "surface");
        Log.d("VFX:COEEngine", "onSurfaceAvailable flushImmediately " + z);
        this.surface = surface;
        getEngine().setSurface(surface, z);
        ArrayList arrayList = this.layers;
        int size = arrayList.size();
        int i3 = 0;
        while (i3 < size) {
            Object obj = arrayList.get(i3);
            i3++;
            ((BaseRenderer) obj).onSizeChanged(i, i2, this.surfaceWidth, this.surfaceHeight);
        }
        this.surfaceWidth = i;
        this.surfaceHeight = i2;
    }

    public void onSurfaceSizeChanged(Surface surface, int i, int i2) {
        Intrinsics.checkNotNullParameter(surface, "surface");
        Log.d("VFX:COEEngine", "onSurfaceSizeChanged");
        if (this.surfaceWidth == i && this.surfaceHeight == i2) {
            return;
        }
        this.surface = surface;
        getEngine().setSurface(surface);
        this.internalCoeEngineListener.onSurfaceChange();
        ArrayList arrayList = this.layers;
        int size = arrayList.size();
        int i3 = 0;
        while (i3 < size) {
            Object obj = arrayList.get(i3);
            i3++;
            ((BaseRenderer) obj).onSizeChanged(i, i2, this.surfaceWidth, this.surfaceHeight);
        }
        this.surfaceWidth = i;
        this.surfaceHeight = i2;
    }

    public boolean onSurfaceDestroyed(Surface surface) {
        Log.d("VFX:COEEngine", "onSurfaceDestroyed");
        this.surface = null;
        getEngine().setSurface(null);
        return true;
    }

    public boolean isPlaying() {
        return this.isPlaying;
    }

    public void start() {
        getEngine().startEngine();
        this.isPlaying = true;
    }

    public void stop() {
        getEngine().stopEngine();
        this.isPlaying = false;
    }

    public void postDraw() {
        getEngine().postDraw();
    }

    public Animator getAnimator(String name) {
        Intrinsics.checkNotNullParameter(name, "name");
        Animator animByName = this.globalAnimators.getAnimByName(name);
        if (animByName != null) {
            return animByName;
        }
        ArrayList arrayList = this.layers;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            BaseRenderer baseRenderer = (BaseRenderer) obj;
            HashMap<String, Animator> animators = baseRenderer.getAnimators();
            if (animators != null && animators.containsKey(name)) {
                HashMap<String, Animator> animators2 = baseRenderer.getAnimators();
                Intrinsics.checkNotNull(animators2);
                Animator animator = animators2.get(name);
                if (animator != null) {
                    return animator;
                }
            }
        }
        return null;
    }

    public void playAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.play(true);
            this.renderUpdateListener.addUpdate(animator);
        }
    }

    public void pauseAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.pause();
        }
    }

    public void restartAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.restart(true);
            this.renderUpdateListener.addUpdate(animator);
        }
    }

    public void addCallback(NativeCallback cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        getEngine().addCallback(cb);
    }

    public void playAnimTo(String key, float f) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.playTo(f);
        }
    }

    public void seekAnimTo(String key, double d2) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.seekTo(d2);
        }
    }

    public void seekAnimToEnd(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.seekToEnd();
        }
    }

    public void stopAllAnim() {
        ArrayList arrayList = this.playingAnim;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            Animator animator = (Animator) obj;
            animator.stop();
            RenderUpdateListener renderUpdateListener = this.renderUpdateListener;
            Intrinsics.checkNotNull(animator);
            renderUpdateListener.removeUpdate(animator);
        }
        this.playingAnim.clear();
    }

    public void stopAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            this.renderUpdateListener.removeUpdate(animator);
            animator.stop();
        }
    }

    public void setAnimMode(String key, Animator.AnimMode mode) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(mode, "mode");
        Animator animator = getAnimator(key);
        if (animator == null) {
            return;
        }
        animator.setMAnimMode(mode);
    }

    public void setAnimSpeed(String key, float f) {
        Intrinsics.checkNotNullParameter(key, "key");
        Animator animator = getAnimator(key);
        if (animator != null) {
            animator.setSpeed(f);
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.api.ICOEEngine
    public int loadCOE2(String effectPath, boolean z, boolean z2) {
        Intrinsics.checkNotNullParameter(effectPath, "effectPath");
        Log.d("VFX:COEEngine", "loadCOE2:" + effectPath);
        try {
            loadAnimProtoCOE2(effectPath + "/" + this.mainSceneId + ".anim", null, z2);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return loadEffect(effectPath, z, z2);
    }

    public int loadEffect(String effectPath, boolean z, boolean z2) {
        Intrinsics.checkNotNullParameter(effectPath, "effectPath");
        int loadEffect = getEngine().loadEffect(effectPath, Boolean.valueOf(z2));
        if (z) {
            getEngine().startEngine();
        }
        return loadEffect;
    }

    public static /* synthetic */ Animator createAnimator$default(COEEngine cOEEngine, AnimatorValue animatorValue, String str, String str2, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: createAnimator");
        }
        if ((i & 2) != 0) {
            str = null;
        }
        if ((i & 4) != 0) {
            str2 = null;
        }
        return cOEEngine.createAnimator(animatorValue, str, str2);
    }

    public final Animator createAnimator(final AnimatorValue animatorValue, final String str, final String str2) {
        for (final AnimLine animLine : animatorValue.getAnimLines()) {
            AnimatorNative.Companion companion = AnimatorNative.Companion;
            animLine.setUpdate(companion.getUpdate());
            animLine.setPop(companion.getPop());
            ChannelData channelData = animLine.getChannelData();
            if (channelData == null) {
                channelData = new ChannelData();
            }
            animLine.setChannelData(channelData);
            final ChannelData channelData2 = animLine.getChannelData();
            Intrinsics.checkNotNull(channelData2);
            channelData2.setName(animLine.getName());
            channelData2.setType(animLine.getType());
            channelData2.setUpdate(new IUpdate() { // from class: com.oplus.vfxsdk.naive.COEEngine$createAnimator$1$1$1
                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndex(ChannelData channelData3, String str3, Object obj, int i) {
                    IUpdate.DefaultImpls.updateValueIndex(this, channelData3, str3, obj, i);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndexKey(ChannelData channelData3, String str3, Object obj, int i, String str4) {
                    IUpdate.DefaultImpls.updateValueIndexKey(this, channelData3, str3, obj, i, str4);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValue(String key, Object value) {
                    Intrinsics.checkNotNullParameter(key, "key");
                    Intrinsics.checkNotNullParameter(value, "value");
                    Event event = new Event();
                    String str3 = str;
                    AnimLine animLine2 = animLine;
                    String str4 = str2;
                    ChannelData channelData3 = channelData2;
                    event.setType(Event.PARAM_BINDING);
                    event.setArgsCount(6);
                    if (str3 == null) {
                        str3 = animLine2.getNodeId();
                    }
                    event.setArg(str3, 0);
                    event.setArg(animLine2.getKey(), 1);
                    event.setArg(animLine2.getType().name(), 2);
                    event.setArg(key, 3);
                    event.setArg(value, 4);
                    if (str4 == null) {
                        str4 = channelData3.getTempKey();
                    }
                    event.setArg(str4, 5);
                    COEEngine.this.cacheParamEventInBatch(event);
                }
            });
            channelData2.initDefaultValue();
        }
        COEExpressions cOEExpressions = this.expression;
        if (cOEExpressions == null) {
            Intrinsics.throwUninitializedPropertyAccessException("expression");
            cOEExpressions = null;
        }
        Animator animator = new Animator(animatorValue, cOEExpressions, null, 4, null);
        animator.setAnimStartListener(new Function0() { // from class: com.oplus.vfxsdk.naive.COEEngine$createAnimator$animator$1$1

            @Override // kotlin.jvm.functions.Function0
            public /* bridge */ /* synthetic */ Object invoke() {
                m893invoke();
                return Unit.INSTANCE;
            }

            /* renamed from: invoke, reason: collision with other method in class */
            public final void m893invoke() {
                Event event = new Event();
                String str3 = str2;
                AnimatorValue animatorValue2 = animatorValue;
                event.setType(10002);
                event.setArgsCount(2);
                event.setArg(0, 0);
                if (str3 == null) {
                    str3 = animatorValue2.getName();
                }
                event.setArg(str3, 1);
                COEEngine.this.cacheParamEventInBatch(event);
                COEEngine.access$getAnimListener$p(COEEngine.this);
            }
        });
        animator.setAnimUpdateListener(new Function1<Float, Unit>() { // from class: com.oplus.vfxsdk.naive.COEEngine$createAnimator$animator$1$2

            public final Unit invoke(Float f) {
                Event event = new Event();
                String str3 = str2;
                AnimatorValue animatorValue2 = animatorValue;
                event.setType(10002);
                event.setArgsCount(3);
                event.setArg(1, 0);
                if (str3 == null) {
                    str3 = animatorValue2.getName();
                }
                event.setArg(str3, 1);
                event.setArg(Float.valueOf(f), 2);
                COEEngine.this.cacheParamEventInBatch(event);
                COEEngine.access$getAnimListener$p(COEEngine.this);
            
            return Unit.INSTANCE;
        }
        });
        animator.setAnimEndListener(new Function0() { // from class: com.oplus.vfxsdk.naive.COEEngine$createAnimator$animator$1$3

            @Override // kotlin.jvm.functions.Function0
            public /* bridge */ /* synthetic */ Object invoke() {
                m894invoke();
                return Unit.INSTANCE;
            }

            /* renamed from: invoke, reason: collision with other method in class */
            public final void m894invoke() {
                Event event = new Event();
                String str3 = str2;
                AnimatorValue animatorValue2 = animatorValue;
                event.setType(10002);
                event.setArgsCount(2);
                event.setArg(2, 0);
                if (str3 == null) {
                    str3 = animatorValue2.getName();
                }
                event.setArg(str3, 1);
                COEEngine.this.cacheParamEventInBatch(event);
                COEEngine.access$getAnimListener$p(COEEngine.this);
            }
        });
        animator.init();
        return animator;
    }

    public final void copyAnimLinkNode(String animName, String nodeId) {
        HashMap<String, AnimatorValue> animParams;
        AnimatorValue animatorValue;
        Intrinsics.checkNotNullParameter(animName, "animName");
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        String str = animName + "_" + nodeId;
        if (this.globalAnimators.getAnimByName(str) != null) {
            Log.i("VFX:COEEngine", "anim already link " + str);
            return;
        }
        COEMiniData cOEMiniData = this.coeMiniData;
        if (cOEMiniData != null && (animParams = cOEMiniData.getAnimParams()) != null && (animatorValue = animParams.get(animName)) != null) {
            this.globalAnimators.putAnim(str, createAnimator(animatorValue, nodeId, str));
            Log.i("VFX:COEEngine", "copyAnimLinkNode " + str);
        }
        mergeChannelData();
    }

    public final void loadAnimProtoCOE2(String str, String str2, boolean z) throws Exception {
        COEMiniData parseAnimProtoCOE2;
        Throwable th;
        if (z) {
            InputStream open = this.context.getAssets().open(str);
            try {
                Log.i("COE_LOGGER", "VFX:COEEngine=>load assetFile:" + str);
                COEParse cOEParse = new COEParse();
                Intrinsics.checkNotNull(open);
                parseAnimProtoCOE2 = cOEParse.parseAnimProtoCOE2(ByteStreamsKt.readBytes(open));
                CloseableKt.closeFinally(open, null);
            } finally {
            }
        } else {
            parseAnimProtoCOE2 = new COEParse().parseAnimProtoCOE2(FilesKt.readBytes(new File(str)));
        }
        this.coeMiniData = parseAnimProtoCOE2;
        synchronized (this.expressionLock) {
            try {
                COEMiniData cOEMiniData = this.coeMiniData;
                Intrinsics.checkNotNull(cOEMiniData);
                COEExpressions expressions = cOEMiniData.getExpressions();
                Intrinsics.checkNotNull(expressions);
                this.expression = expressions;
                for (Pair pair : this.pendingExprUpdates) {
                    try {
                        String str3 = (String) pair.getFirst();
                        Object second = pair.getSecond();
                        if (second instanceof Float) {
                            COEExpressions cOEExpressions = this.expression;
                            if (cOEExpressions == null) {
                                Intrinsics.throwUninitializedPropertyAccessException("expression");
                                cOEExpressions = null;
                            }
                            cOEExpressions.define(str3, ((Number) second).floatValue());
                        } else if (second instanceof String) {
                            COEExpressions cOEExpressions2 = this.expression;
                            if (cOEExpressions2 == null) {
                                Intrinsics.throwUninitializedPropertyAccessException("expression");
                                cOEExpressions2 = null;
                            }
                            cOEExpressions2.define(str3, (String) second);
                        }
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                }
                this.pendingExprUpdates.clear();
                Unit unit = Unit.INSTANCE;
                COEMiniData cOEMiniData2 = this.coeMiniData;
                Intrinsics.checkNotNull(cOEMiniData2);
                HashMap<String, AnimatorValue> animParams = cOEMiniData2.getAnimParams();
                if (animParams != null) {
                    for (Map.Entry<String, AnimatorValue> entry : animParams.entrySet()) {
                        Animator createAnimator$default = createAnimator$default(this, entry.getValue(), null, null, 6, null);
                        if (str2 != null) {
                            this.globalAnimators.putAnim(str2 + "/" + ((Object) entry.getKey()), createAnimator$default);
                        } else {
                            this.globalAnimators.putAnim(entry.getKey(), createAnimator$default);
                        }
                    }
                }
                COEMiniData cOEMiniData3 = this.coeMiniData;
                Intrinsics.checkNotNull(cOEMiniData3);
                ExprExtra[] exprExtras = cOEMiniData3.getExprExtras();
                if (exprExtras != null) {
                }
                mergeChannelData();
                LinkProxyImpl linkProxyImpl = new LinkProxyImpl(new ArrayList(), this.playerMap, this.notifiers);
                ConcurrentHashMap anims = this.globalAnimators.getAnims();
                linkProxyImpl.bindAnimators(anims);
                Iterator it = anims.entrySet().iterator();
                while (it.hasNext()) {
                    ((Animator) ((Map.Entry) it.next()).getValue()).setILinkProxy(linkProxyImpl);
                }
                handleExtraExprEvent();
            } catch (Throwable th3) {
                th = th3;
            }
        }
    }

    public final void mergeChannelData() {
        HashMap hashMap = new HashMap();
        Iterator it = this.globalAnimators.getAnims().entrySet().iterator();
        while (it.hasNext()) {
            for (AnimLine animLine : ((Animator) ((Map.Entry) it.next()).getValue()).getData().getAnimLines()) {
                if (hashMap.containsKey(animLine.getMapKey())) {
                    animLine.setChannelData((ChannelData) hashMap.get(animLine.getMapKey()));
                } else {
                    Pair<String, String> mapKey = animLine.getMapKey();
                    ChannelData channelData = animLine.getChannelData();
                    Intrinsics.checkNotNull(channelData);
                    hashMap.put(mapKey, channelData);
                }
            }
        }
    }

    public final void loadPrefabAnim(String str, String str2, boolean z) throws Exception {
        COEMiniData parseAnimProtoCOE2;
        if (z) {
            InputStream open = this.context.getAssets().open(str);
            try {
                Log.i("COE_LOGGER", "VFX:COEEngine=>load assetFile:" + str);
                COEParse cOEParse = new COEParse();
                Intrinsics.checkNotNull(open);
                parseAnimProtoCOE2 = cOEParse.parseAnimProtoCOE2(ByteStreamsKt.readBytes(open));
                CloseableKt.closeFinally(open, null);
            } finally {
            }
        } else {
            parseAnimProtoCOE2 = new COEParse().parseAnimProtoCOE2(FilesKt.readBytes(new File(str)));
        }
        HashMap<String, AnimatorValue> animParams = parseAnimProtoCOE2.getAnimParams();
        if (animParams != null) {
            for (Map.Entry<String, AnimatorValue> entry : animParams.entrySet()) {
                Animator createAnimator$default = createAnimator$default(this, entry.getValue(), null, null, 6, null);
                this.globalAnimators.putAnim(str2 + "/" + ((Object) entry.getKey()), createAnimator$default);
            }
        }
        ExprExtra[] exprExtras = parseAnimProtoCOE2.getExprExtras();
        if (exprExtras != null) {
        }
        mergeChannelData();
        LinkProxyImpl linkProxyImpl = new LinkProxyImpl(new ArrayList(), this.playerMap, this.notifiers);
        ConcurrentHashMap anims = this.globalAnimators.getAnims();
        linkProxyImpl.bindAnimators(anims);
        Iterator it = anims.entrySet().iterator();
        while (it.hasNext()) {
            ((Animator) ((Map.Entry) it.next()).getValue()).setILinkProxy(linkProxyImpl);
        }
        handleExtraExprEvent();
    }

    public final void cacheParamEventInBatch(Event event) {
        this.pendingParameters.add(event);
    }

    public final void flushParamEventBatch() {
        int size = this.pendingParameters.size();
        if (size == 0) {
            return;
        }
        Trace.beginSection("flushParamEventBatch:" + size);
        Event event = new Event();
        event.setType(Event.PARAM_BATCH_BINDING);
        ArrayList arrayList = new ArrayList(this.pendingParameters);
        this.pendingParameters.clear();
        event.setArgsCount(1);
        event.setArg(serializeEvents(arrayList), 0);
        EventCenter.postEvent(event);
        Trace.endSection();
    }

    public final ByteBuffer serializeEvents(Collection collection) {
        Iterator it = collection.iterator();
        int i = 0;
        while (it.hasNext()) {
            i += estimateEventSize((Event) it.next());
        }
        ByteBuffer allocateDirect = ByteBuffer.allocateDirect(i);
        allocateDirect.order(ByteOrder.nativeOrder());
        Iterator it2 = collection.iterator();
        while (it2.hasNext()) {
            Event event = (Event) it2.next();
            Intrinsics.checkNotNull(allocateDirect);
            writeEventToBuffer(event, allocateDirect);
        }
        allocateDirect.flip();
        return allocateDirect;
    }

    public final void writeEventToBuffer(Event event, ByteBuffer byteBuffer) {
        byteBuffer.putInt(event.getType());
        byteBuffer.putInt(event.getArgsCount());
        int argsCount = event.getArgsCount();
        for (int i = 0; i < argsCount; i++) {
            Object arg = event.getArg(i);
            if (arg == null) {
                byteBuffer.put((byte) 0);
            } else if (arg instanceof Integer) {
                byteBuffer.putInt(1);
                Intrinsics.checkNotNull(arg);
                byteBuffer.putInt(((Number) arg).intValue());
            } else if (arg instanceof Float) {
                byteBuffer.putInt(2);
                Intrinsics.checkNotNull(arg);
                byteBuffer.putFloat(((Number) arg).floatValue());
            } else if (arg instanceof float[]) {
                byteBuffer.putInt(3);
                float[] fArr = (float[]) arg;
                byteBuffer.putInt(fArr.length);
                Intrinsics.checkNotNull(arg);
                for (float f : fArr) {
                    byteBuffer.putFloat(f);
                }
            } else if (arg instanceof String) {
                byteBuffer.putInt(4);
                Intrinsics.checkNotNull(arg);
                byte[] bytes = ((String) arg).getBytes(Charsets.UTF_8);
                Intrinsics.checkNotNullExpressionValue(bytes, "this as java.lang.String).getBytes(charset)");
                byteBuffer.putInt(bytes.length);
                byteBuffer.put(bytes);
            } else if (arg instanceof ByteBuffer) {
                byteBuffer.putInt(5);
                ByteBuffer byteBuffer2 = (ByteBuffer) arg;
                byteBuffer.putInt(byteBuffer2.remaining());
                byteBuffer.put(byteBuffer2);
            } else if (arg instanceof Event) {
                byteBuffer.putInt(6);
                Intrinsics.checkNotNull(arg);
                writeEventToBuffer((Event) arg, byteBuffer);
            } else {
                Intrinsics.checkNotNull(arg);
                Log.w("VFX:COEEngine", "Unsupported argument type: " + arg.getClass().getName());
            }
        }
    }

    public final int estimateEventSize(Event event) {
        int i;
        int argsCount = event.getArgsCount();
        int i2 = 8;
        for (int i3 = 0; i3 < argsCount; i3++) {
            Object arg = event.getArg(i3);
            int i4 = i2 + 4;
            if (arg != null) {
                i = 4;
                if (!(arg instanceof Integer) && !(arg instanceof Float)) {
                    if (arg instanceof float[]) {
                        i = 4 + ((float[]) arg).length * 4;
                    } else if (arg instanceof String) {
                        Intrinsics.checkNotNull(arg);
                        byte[] bytes = ((String) arg).getBytes(Charsets.UTF_8);
                        Intrinsics.checkNotNullExpressionValue(bytes, "this as java.lang.String).getBytes(charset)");
                        i = 4 + bytes.length;
                    } else if (arg instanceof Event) {
                        Intrinsics.checkNotNull(arg);
                        i = estimateEventSize((Event) arg);
                    } else {
                        Intrinsics.checkNotNull(arg);
                        Log.e("VFX:COEEngine", "Unknown argument type: " + arg.getClass().getName());
                        i = 4;
                    }
                }
                i2 = i4 + i;
            }
            i = 0;
            i2 = i4 + i;
        }
        return i2;
    }
}
