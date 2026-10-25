package com.oplus.vfxsdk.naive.parse;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.os.Trace;
import android.util.Base64;
import android.util.Log;
import android.view.animation.PathInterpolator;
import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.ViewEntity;
import com.oplus.vfxsdk.common.AbsAnimator;
import com.oplus.vfxsdk.common.Anim;
import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.AnimatorValue;
import com.oplus.vfxsdk.common.COEData;
import com.oplus.vfxsdk.common.ChannelData;
import com.oplus.vfxsdk.common.Effect;
import com.oplus.vfxsdk.common.Layer;
import com.oplus.vfxsdk.common.PassParams;
import com.oplus.vfxsdk.common.PostProcessorData;
import com.oplus.vfxsdk.common.RendPass;
import com.oplus.vfxsdk.common.StatusAnim;
import com.oplus.vfxsdk.common.TransformData;
import com.oplus.vfxsdk.common.Uniform;
import com.oplus.vfxsdk.common.UniformType;
import com.oplus.vfxsdk.common.UniformValue;
import com.oplus.vfxsdk.common.api.ILinkProxy;
import com.oplus.vfxsdk.common.parameter.ICallback;
import com.oplus.vfxsdk.common.parameter.IParameter;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import com.oplus.vfxsdk.common.parameter.Param;
import com.oplus.vfxsdk.common.parameter.ParameterFloat;
import com.oplus.vfxsdk.common.parameter.ParameterFloatArray;
import com.oplus.vfxsdk.common.parameter.ParameterInt;
import com.oplus.vfxsdk.common.perf.AnimStat;
import com.oplus.vfxsdk.common.perf.FileStat;
import com.oplus.vfxsdk.common.perf.ImgStat;
import com.oplus.vfxsdk.common.perf.StatUtil;
import com.oplus.vfxsdk.naive.coe.api.IAnimListener;
import com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener;
import com.oplus.vfxsdk.naive.coe.engine.BaseRenderer;
import com.oplus.vfxsdk.naive.coe.engine.Material;
import com.oplus.vfxsdk.naive.coe.engine.NativeEngine;
import com.oplus.vfxsdk.naive.coe.engine.NativeRenderer;
import com.oplus.vfxsdk.naive.coe.engine.ParticleEffect;
import com.oplus.vfxsdk.naive.coe.engine.ParticleEmitter;
import com.oplus.vfxsdk.naive.coe.engine.Pass;
import com.oplus.vfxsdk.naive.coe.engine.PostProcessor;
import com.oplus.vfxsdk.naive.coe.engine.RenderTexture;
import com.oplus.vfxsdk.naive.coe.engine.TexCreateInfo;
import com.oplus.vfxsdk.naive.coe.engine.Texture;
import com.oplus.vfxsdk.naive.coe.engine.Transform;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IndexedValue;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.Ref;
import kotlin.text.Charsets;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
/* loaded from: classes4.dex */
public final class COERenderer extends BaseRenderer {
    private final String TAG;
    private String[] animListenedList;
    private IAnimListener animListener;
    private HashMap<String, AnimTracker> animTracker;
    private AbsAnimator animator;
    private final IUpdate builtinUpdate;
    private final boolean cacheData;
    private final COEData coeData;
    private final float height;
    private final ArrayList<SystemUniform> iResolution;
    private final int layerIndex;
    private final float[] layout;
    private float layoutHeight;
    private float layoutWidth;
    private ICOEEngineListener renderListener;
    private final float[] rotation;
    private final HashMap<String, RenderTexture> rt;
    private final float[] scale;
    private final HashMap<String, StatusData[]> statusAnim;
    private final float width;

    public final void setAnimListener(IAnimListener listener) {
    }

    public /* synthetic */ COERenderer(NativeEngine nativeEngine, float f, float f2, ICOEEngineListener iCOEEngineListener, COEData cOEData, int i, boolean z, ILinkProxy iLinkProxy, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(nativeEngine, f, f2, (i2 & 8) != 0 ? null : iCOEEngineListener, cOEData, i, (i2 & 64) != 0 ? false : z, iLinkProxy);
    }

    public final float getWidth() {
        return this.width;
    }

    public final float getHeight() {
        return this.height;
    }

    public final ICOEEngineListener getRenderListener() {
        return this.renderListener;
    }

    public final void setRenderListener(ICOEEngineListener iCOEEngineListener) {
        this.renderListener = iCOEEngineListener;
    }

    public final COEData getCoeData() {
        return this.coeData;
    }

    public final boolean getCacheData() {
        return this.cacheData;
    }

    public COERenderer(final NativeEngine engine, float f, float f2, ICOEEngineListener iCOEEngineListener, COEData coeData, int i, boolean z, ILinkProxy linkProxy) {
        super(engine, i);
        HashMap animators;
        HashMap uniformMaps;
        Intrinsics.checkNotNullParameter(engine, "engine");
        Intrinsics.checkNotNullParameter(coeData, "coeData");
        Intrinsics.checkNotNullParameter(linkProxy, "linkProxy");
        this.width = f;
        this.height = f2;
        this.renderListener = iCOEEngineListener;
        this.coeData = coeData;
        this.layerIndex = i;
        this.cacheData = z;
        this.TAG = "VFX:COERenderer";
        this.statusAnim = new HashMap<>();
        this.rt = new HashMap<>();
        this.iResolution = new ArrayList<>();
        this.layoutWidth = 1080.0f;
        this.layoutHeight = 2400.0f;
        this.layout = new float[]{0.0f, 0.0f, 1080.0f, 2400.0f};
        float[] fArr = new float[3];
        for (int i2 = 0; i2 < 3; i2++) {
            fArr[i2] = 1.0f;
        }
        this.scale = fArr;
        float[] fArr2 = new float[3];
        for (int i3 = 0; i3 < 3; i3++) {
            fArr2[i3] = 0.0f;
        }
        this.rotation = fArr2;
        this.animator = new AnimatorNative(this.coeData, this.layerIndex);
        this.builtinUpdate = new IUpdate() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$builtinUpdate$1
            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValueIndex(ChannelData channelData, String str, Object obj, int i4) {
                IUpdate.DefaultImpls.updateValueIndex(this, channelData, str, obj, i4);
            }

            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValueIndexKey(ChannelData channelData, String str, Object obj, int i4, String str2) {
                IUpdate.DefaultImpls.updateValueIndexKey(this, channelData, str, obj, i4, str2);
            }

            @Override // com.oplus.vfxsdk.common.parameter.IUpdate
            public void updateValue(String key, Object value) {
                float[] fArr3;
                float[] fArr4;
                float[] fArr5;
                float[] fArr6;
                float[] fArr7;
                float[] fArr8;
                float[] fArr9;
                float[] fArr10;
                Intrinsics.checkNotNullParameter(key, "key");
                Intrinsics.checkNotNullParameter(value, "value");
                float[] fArr11 = (float[]) value;
                switch (key.hashCode()) {
                    case -192516410:
                        if (key.equals("builtin_layout")) {
                            fArr3 = COERenderer.this.layout;
                            fArr3[2] = fArr11[0];
                            fArr4 = COERenderer.this.layout;
                            fArr4[3] = fArr11[1];
                            break;
                        }
                        break;
                    case -7974665:
                        if (key.equals("builtin_rotate")) {
                            fArr5 = COERenderer.this.rotation;
                            fArr5[0] = fArr11[0];
                            fArr6 = COERenderer.this.rotation;
                            fArr6[1] = fArr11[1];
                            break;
                        }
                        break;
                    case 554480174:
                        if (key.equals("builtin_scale")) {
                            fArr7 = COERenderer.this.scale;
                            fArr7[0] = fArr11[0];
                            fArr8 = COERenderer.this.scale;
                            fArr8[1] = fArr11[1];
                            break;
                        }
                        break;
                    case 952338482:
                        if (key.equals("builtin_translate")) {
                            fArr9 = COERenderer.this.layout;
                            fArr9[0] = fArr11[0];
                            fArr10 = COERenderer.this.layout;
                            fArr10[1] = fArr11[1];
                            break;
                        }
                        break;
                }
                COERenderer.this.updateTransform();
            }
        };
        setLayer(this.coeData.getLayers()[this.layerIndex]);
        initRenderPass();
        long currentTimeMillis = System.currentTimeMillis();
        AbsAnimator animator = getAnimator();
        if (animator != null) {
            animator.initUniformMap();
        }
        AbsAnimator animator2 = getAnimator();
        if (animator2 != null && (uniformMaps = animator2.getUniformMaps()) != null) {
            for (Object ue : uniformMaps.entrySet()) {
                Map.Entry entry = (Map.Entry) ue;
                final int intValue = ((Number) entry.getKey()).intValue();
                for (Object ue2 : ((HashMap) entry.getValue()).entrySet()) {
                    Map.Entry entry2 = (Map.Entry) ue2;
                    final ChannelData channelData = (ChannelData) entry2.getValue();
                    channelData.setUpdate(new IUpdate() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$1$1$1

                        /* loaded from: classes4.dex */
                        public /* synthetic */ class WhenMappings {
                            public static final /* synthetic */ int[] $EnumSwitchMapping$0;

                            static {
                                int[] iArr = new int[UniformType.values().length];
                                try {
                                    iArr[UniformType.Vec2.ordinal()] = 1;
                                } catch (NoSuchFieldError unused) {
                                }
                                try {
                                    iArr[UniformType.Vec3.ordinal()] = 2;
                                } catch (NoSuchFieldError unused2) {
                                }
                                try {
                                    iArr[UniformType.Vec4.ordinal()] = 3;
                                } catch (NoSuchFieldError unused3) {
                                }
                                try {
                                    iArr[UniformType.Color.ordinal()] = 4;
                                } catch (NoSuchFieldError unused4) {
                                }
                                try {
                                    iArr[UniformType.Int.ordinal()] = 5;
                                } catch (NoSuchFieldError unused5) {
                                }
                                try {
                                    iArr[UniformType.Range.ordinal()] = 6;
                                } catch (NoSuchFieldError unused6) {
                                }
                                try {
                                    iArr[UniformType.Float.ordinal()] = 7;
                                } catch (NoSuchFieldError unused7) {
                                }
                                $EnumSwitchMapping$0 = iArr;
                            }
                        }

                        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                        public void updateValueIndex(ChannelData channelData2, String str, Object obj, int i4) {
                            IUpdate.DefaultImpls.updateValueIndex(this, channelData2, str, obj, i4);
                        }

                        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                        public void updateValueIndexKey(ChannelData channelData2, String str, Object obj, int i4, String str2) {
                            IUpdate.DefaultImpls.updateValueIndexKey(this, channelData2, str, obj, i4, str2);
                        }

                        @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                        public void updateValue(String key, Object value) {
                            Intrinsics.checkNotNullParameter(key, "key");
                            Intrinsics.checkNotNullParameter(value, "value");
                            switch (WhenMappings.$EnumSwitchMapping$0[channelData.getType().ordinal()]) {
                                case 1:
                                case 2:
                                case 3:
                                case 4:
                                    COERenderer cOERenderer = COERenderer.this;
                                    int i4 = intValue;
                                    float[] fArr3 = (float[]) value;
                                    ArrayList arrayList = new ArrayList(fArr3.length);
                                    for (float f3 : fArr3) {
                                        Intrinsics.checkNotNull(Float.valueOf(f3), "null cannot be cast to non-null type kotlin.Any");
                                        arrayList.add(Float.valueOf(f3));
                                    }
                                    Object[] array = arrayList.toArray(new Object[0]);
                                    cOERenderer.setParameterCache(i4, key, true, Arrays.copyOf(array, array.length));
                                    return;
                                case 5:
                                case 6:
                                case 7:
                                    COERenderer.this.setParameterCache(intValue, key, true, value);
                                    return;
                                default:
                                    return;
                            }
                        }
                    });
                }
            }
        }
        ICallback iCallback = new ICallback() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$cb$1
            @Override // com.oplus.vfxsdk.common.parameter.ICallback
            public void callback(Object... value) {
                Intrinsics.checkNotNullParameter(value, "value");
                Object obj = value[2];
                if ((obj instanceof Float) || (obj instanceof Integer)) {
                    COERenderer cOERenderer = COERenderer.this;
                    Object obj2 = value[0];
                    Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.Int");
                    int intValue2 = ((Integer) obj2).intValue();
                    Object obj3 = value[1];
                    Intrinsics.checkNotNull(obj3, "null cannot be cast to non-null type kotlin.String");
                    cOERenderer.setParameterCache(intValue2, (String) obj3, true, value[2]);
                    return;
                }
                if (obj instanceof float[]) {
                    COERenderer cOERenderer2 = COERenderer.this;
                    Object obj4 = value[0];
                    Intrinsics.checkNotNull(obj4, "null cannot be cast to non-null type kotlin.Int");
                    int intValue3 = ((Integer) obj4).intValue();
                    Object obj5 = value[1];
                    Intrinsics.checkNotNull(obj5, "null cannot be cast to non-null type kotlin.String");
                    Object obj6 = value[2];
                    Intrinsics.checkNotNull(obj6, "null cannot be cast to non-null type kotlin.FloatArray");
                    Float[] typedArray = ArraysKt.toTypedArray((float[]) obj6);
                    cOERenderer2.setParameterCache(intValue3, (String) obj5, true, Arrays.copyOf(typedArray, typedArray.length));
                }
            }
        };
        AbsAnimator animator3 = getAnimator();
        if (animator3 != null) {
            AbsAnimator.initStateParams$default(animator3, iCallback, null, 0L, 6, null);
        }
        AbsAnimator animator4 = getAnimator();
        if (animator4 != null) {
            animator4.setLinkProxy(linkProxy);
        }
        AbsAnimator animator5 = getAnimator();
        if (animator5 != null) {
            AbsAnimator.initAnimators$default(animator5, null, null, 2, null);
        }
        AbsAnimator animator6 = getAnimator();
        if (animator6 != null && (animators = animator6.getAnimators()) != null) {
            final Function2 function2 = new Function2<String, Animator, Unit>() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer.2

                public final Unit invoke(final String key, Animator anim) {
                    Intrinsics.checkNotNullParameter(key, "key");
                    Intrinsics.checkNotNullParameter(anim, "anim");
                    final COERenderer cOERenderer = COERenderer.this;
                    final NativeEngine nativeEngine = engine;
                    anim.setAnimStartListener(new Function0() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer.2.1

                        @Override // kotlin.jvm.functions.Function0
                        public /* bridge */ /* synthetic */ Object invoke() {
                            m898invoke();
                            return Unit.INSTANCE;
                        }

                        /* renamed from: invoke, reason: collision with other method in class */
                        public final void m898invoke() {
                            Log.i("COE_LOGGER", COERenderer.this.getTAG() + "=>onAnimStart: java animator " + key);
                            nativeEngine.onAnimStart(COERenderer.this.getLayerIndex(), key);
                        }
                    });
                    final COERenderer cOERenderer2 = COERenderer.this;
                    final NativeEngine nativeEngine2 = engine;
                    anim.setAnimEndListener(new Function0() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer.2.2

                        @Override // kotlin.jvm.functions.Function0
                        public /* bridge */ /* synthetic */ Object invoke() {
                            m899invoke();
                            return Unit.INSTANCE;
                        }

                        /* renamed from: invoke, reason: collision with other method in class */
                        public final void m899invoke() {
                            Log.i("COE_LOGGER", COERenderer.this.getTAG() + "=>onAnimEnd: java animator " + key);
                            nativeEngine2.onAnimEnd(COERenderer.this.getLayerIndex(), key);
                        }
                    });
                
            return Unit.INSTANCE;
        }
            };
            animators.forEach(new BiConsumer() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    COERenderer._init_$lambda$2(function2, obj, obj2);
                }
            });
        }
        HashMap<String, AnimatorValue> animParams = getLayer().getAnimParams();
        if (animParams != null) {
            AbsAnimator animator7 = getAnimator();
            Intrinsics.checkNotNull(animator7, "null cannot be cast to non-null type com.oplus.vfxsdk.naive.parse.AnimatorNative");
            ((AnimatorNative) animator7).initBuiltinAnimMap(animParams, this.builtinUpdate);
        }
        initTransform();
        initParticle();
        initPostProcessor();
        Trace.endSection();
        Trace.beginSection("onStart");
        ICOEEngineListener iCOEEngineListener2 = this.renderListener;
        if (iCOEEngineListener2 != null) {
            iCOEEngineListener2.onStart();
        }
        Trace.endSection();
        FileStat fileStat = StatUtil.Companion.getFileStat(this.coeData.getName());
        if (fileStat != null) {
            fileStat.setLoadAnimatorTime(fileStat.getLoadAnimatorTime() + ((int) (System.currentTimeMillis() - currentTimeMillis)));
        }
        Log.i("COE_LOGGER", this.TAG + "=>onStart time: " + (System.currentTimeMillis() - currentTimeMillis));
        this.animTracker = new HashMap<>();
    }

    public final String getTAG() {
        return this.TAG;
    }

    public final HashMap<String, StatusData[]> getStatusAnim() {
        return this.statusAnim;
    }

    public final HashMap<String, RenderTexture> getRt() {
        return this.rt;
    }

    public final ArrayList<SystemUniform> getIResolution() {
        return this.iResolution;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer, com.oplus.vfxsdk.common.IAnimator
    public AbsAnimator getAnimator() {
        return this.animator;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void setAnimator(AbsAnimator absAnimator) {
        this.animator = absAnimator;
    }

    public final IUpdate getBuiltinUpdate() {
        return this.builtinUpdate;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void _init_$lambda$2(Function2 tmp0, Object obj, Object obj2) {
        Intrinsics.checkNotNullParameter(tmp0, "$tmp0");
        tmp0.invoke(obj, obj2);
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onRenderStart() {
        super.onRenderStart();
        Log.d("COE_LOGGER", this.TAG + "=>onRenderStart");
        ICOEEngineListener iCOEEngineListener = this.renderListener;
        if (iCOEEngineListener != null) {
            iCOEEngineListener.onRenderStart();
        }
    }

    public final void setAnimListenedList(String[] list) {
        Intrinsics.checkNotNullParameter(list, "list");
        this.animListenedList = list;
        getEngine().setAnimListenedList(list);
    }

    /* loaded from: classes4.dex */
    public final class AnimTracker {
        public long duration;
        public long endTime;
        public long startTime;

        public AnimTracker() {
        }

        public final long getStartTime() {
            return this.startTime;
        }

        public final void setStartTime(long j) {
            this.startTime = j;
        }

        public final long getEndTime() {
            return this.endTime;
        }

        public final void setEndTime(long j) {
            this.endTime = j;
        }

        public final long getDuration() {
            return this.duration;
        }

        public final void setDuration(long j) {
            this.duration = j;
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer, com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimStart(final String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        HashMap<String, AnimTracker> hashMap = this.animTracker;
        AnimTracker animTracker = new AnimTracker();
        animTracker.setStartTime(System.currentTimeMillis());
        hashMap.put(key, animTracker);
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                COERenderer.onAnimStart$lambda$6(COERenderer.this, key);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onAnimStart$lambda$6(COERenderer this$0, String key) {
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        Intrinsics.checkNotNullParameter(key, "$key");
        this$0.getClass();
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer, com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimUpdate(final String key, final double time, final float... values) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(values, "values");
        super.onAnimUpdate(key, time, Arrays.copyOf(values, values.length));
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                COERenderer.onAnimUpdate$lambda$7(COERenderer.this, key, time, values);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onAnimUpdate$lambda$7(COERenderer this$0, String key, double d2, float[] values) {
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        Intrinsics.checkNotNullParameter(key, "$key");
        Intrinsics.checkNotNullParameter(values, "$values");
        this$0.getClass();
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer, com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimEnd(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        AnimTracker animTracker = this.animTracker.get(key);
        if (animTracker != null) {
            animTracker.setEndTime(System.currentTimeMillis());
            animTracker.setDuration(animTracker.getEndTime() - animTracker.getStartTime());
            FileStat fileStat = StatUtil.Companion.getFileStat(this.coeData.getName());
            if (fileStat != null) {
                AnimTracker animTracker2 = this.animTracker.get(key);
                Intrinsics.checkNotNull(animTracker2);
                long startTime = animTracker2.getStartTime();
                AnimTracker animTracker3 = this.animTracker.get(key);
                Intrinsics.checkNotNull(animTracker3);
                long endTime = animTracker3.getEndTime();
                AnimTracker animTracker4 = this.animTracker.get(key);
                Intrinsics.checkNotNull(animTracker4);
                long duration = animTracker4.getDuration();
                fileStat.getPlayAnim().add(new AnimStat(key, startTime, endTime, duration));
            }
        }
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                COERenderer.onAnimEnd$lambda$10(COERenderer.this, key);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onAnimEnd$lambda$10(COERenderer this$0, String key) {
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        Intrinsics.checkNotNullParameter(key, "$key");
        this$0.getClass();
    }

    public final void forceReset(String stateKey) {
        HashMap<String, PassParams[]> params;
        PassParams[] passParamsArr;
        float floatValue;
        Intrinsics.checkNotNullParameter(stateKey, "stateKey");
        AbsAnimator animator = getAnimator();
        if ((animator != null ? animator.getDefaultPassParam() : null) == null || (params = getLayer().getParams()) == null || (passParamsArr = params.get(stateKey)) == null) {
            return;
        }
        for (IndexedValue indexedValue : ArraysKt.withIndex(passParamsArr)) {
            int component1 = indexedValue.component1();
            for (UniformValue uniformValue : ((PassParams) indexedValue.component2()).getUniformPrams()) {
                AbsAnimator animator2 = getAnimator();
                ArrayList defaultPassParam = animator2 != null ? animator2.getDefaultPassParam() : null;
                Intrinsics.checkNotNull(defaultPassParam);
                IParameter iParameter = (IParameter) ((Map) defaultPassParam.get(component1)).get(uniformValue.getName());
                if (iParameter instanceof ParameterFloat) {
                    Object obj = uniformValue.getValues()[0];
                    Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Float");
                    ((ParameterFloat) iParameter).updateValue((Float) obj);
                } else if (iParameter instanceof ParameterInt) {
                    Object obj2 = uniformValue.getValues()[0];
                    Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.Int");
                    ((ParameterInt) iParameter).updateValue((Integer) obj2);
                } else if (iParameter instanceof ParameterFloatArray) {
                    ParameterFloatArray parameterFloatArray = (ParameterFloatArray) iParameter;
                    Object[] values = uniformValue.getValues();
                    ArrayList arrayList = new ArrayList(values.length);
                    for (Object obj3 : values) {
                        if (obj3 instanceof Integer) {
                            floatValue = ((Number) obj3).intValue();
                        } else {
                            if (!(obj3 instanceof Float)) {
                                throw new IllegalArgumentException("cannot convert");
                            }
                            floatValue = ((Number) obj3).floatValue();
                        }
                        arrayList.add(Float.valueOf(floatValue));
                    }
                    parameterFloatArray.updateValue(CollectionsKt.toFloatArray(arrayList));
                }
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void onTriger(final String stateKey, boolean isSeekMode, final Function0 endCb) {
        PassParams[] passParamsArr;
        IParameter iParameter;
        Intrinsics.checkNotNullParameter(stateKey, "stateKey");
        synchronized (this) {
            try {
                HashMap<String, PassParams[]> params = getLayer().getParams();
                if (params != null && (passParamsArr = params.get(stateKey)) != null) {
                    final Ref.IntRef ref$IntRef = new Ref.IntRef();
                    final Ref.IntRef ref$IntRef2 = new Ref.IntRef();
                    Intrinsics.checkNotNull(passParamsArr);
                    for (IndexedValue indexedValue : ArraysKt.withIndex(passParamsArr)) {
                        int component1 = indexedValue.component1();
                        for (UniformValue uniformValue : ((PassParams) indexedValue.component2()).getUniformPrams()) {
                            AbsAnimator animator = getAnimator();
                            ArrayList defaultPassParam = animator != null ? animator.getDefaultPassParam() : null;
                            Intrinsics.checkNotNull(defaultPassParam);
                            Map map = (Map) CollectionsKt.getOrNull(defaultPassParam, component1);
                            if (map != null && (iParameter = (IParameter) map.get(uniformValue.getName())) != null) {
                                iParameter.setAnimStartListener(new Function0() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$onTriger$1$1$1$1$1

                                    @Override // kotlin.jvm.functions.Function0
                                    public /* bridge */ /* synthetic */ Object invoke() {
                                        m900invoke();
                                        return Unit.INSTANCE;
                                    }

                                    /* renamed from: invoke, reason: collision with other method in class */
                                    public final void m900invoke() {
                                        AbsAnimator animator2 = COERenderer.this.getAnimator();
                                        if (animator2 != null) {
                                            Ref.IntRef ref$IntRef3 = ref$IntRef;
                                            int i = ref$IntRef3.element + 1;
                                            ref$IntRef3.element = i;
                                            if (i == animator2.getStateAnimatorStartedCount()) {
                                                Log.i("COE_LOGGER", COERenderer.this.getTAG() + "=>onAnimStart: java animator callback " + stateKey);
                                                COERenderer.this.getEngine().onAnimStart(COERenderer.this.getLayerIndex(), stateKey);
                                                ref$IntRef3.element = 0;
                                            }
                                        }
                                    }
                                });
                                iParameter.setAnimEndListener(new Function0() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$onTriger$1$1$1$1$2

                                    @Override // kotlin.jvm.functions.Function0
                                    public /* bridge */ /* synthetic */ Object invoke() {
                                        m901invoke();
                                        return Unit.INSTANCE;
                                    }

                                    /* renamed from: invoke, reason: collision with other method in class */
                                    public final void m901invoke() {
                                        AbsAnimator animator2 = COERenderer.this.getAnimator();
                                        if (animator2 != null) {
                                            Ref.IntRef ref$IntRef3 = ref$IntRef2;
                                            int i = ref$IntRef3.element + 1;
                                            ref$IntRef3.element = i;
                                            if (i == animator2.getStateAnimatorStartedCount()) {
                                                Log.i("COE_LOGGER", "COERenderer: onAnimEnd, java animator callback " + stateKey);
                                                COERenderer.this.getEngine().onAnimEnd(COERenderer.this.getLayerIndex(), stateKey);
                                                ref$IntRef3.element = 0;
                                            }
                                        }
                                    }
                                });
                                if (endCb != null) {
                                    iParameter.setAnimEndListener(new Function0() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$onTriger$1$1$1$1$3$1

                                        @Override // kotlin.jvm.functions.Function0
                                        public /* bridge */ /* synthetic */ Object invoke() {
                                            m902invoke();
                                            return Unit.INSTANCE;
                                        }

                                        /* renamed from: invoke, reason: collision with other method in class */
                                        public final void m902invoke() {
                                            AbsAnimator animator2 = COERenderer.this.getAnimator();
                                            if (animator2 != null) {
                                            Ref.IntRef ref$IntRef3 = ref$IntRef2;
                                                int i = ref$IntRef3.element + 1;
                                                ref$IntRef3.element = i;
                                                if (i == animator2.getStateAnimatorStartedCount()) {
                                                    endCb.invoke();
                                                    String tag = COERenderer.this.getTAG();
                                                    AbsAnimator animator3 = COERenderer.this.getAnimator();
                                                    Log.i("COE_LOGGER", tag + "=>onTriger endCb " + (animator3 != null ? Integer.valueOf(animator3.getStateAnimatorStartedCount()) : null));
                                                }
                                            }
                                        }
                                    });
                                }
                            }
                        }
                    }
                }
                super.onTriger(stateKey, isSeekMode, endCb);
                Unit unit = Unit.INSTANCE;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public List<String> getAllTrigerState() {
        Set<String> keySet;
        HashMap<String, PassParams[]> params = getLayer().getParams();
        if (params == null || (keySet = params.keySet()) == null) {
            return null;
        }
        return CollectionsKt.toList(keySet);
    }

    public static /* synthetic */ Texture createTexture$default(COERenderer cOERenderer, String str, TexCreateInfo.WrapMode wrapMode, boolean z, TexCreateInfo.FilterMode filterMode, TexCreateInfo.PixelFormat pixelFormat, int i, Object obj) {
        if ((i & 4) != 0) {
            z = true;
        }
        boolean z2 = z;
        if ((i & 8) != 0) {
            filterMode = TexCreateInfo.FilterMode.NEAREST;
        }
        TexCreateInfo.FilterMode filterMode2 = filterMode;
        if ((i & 16) != 0) {
            pixelFormat = TexCreateInfo.PixelFormat.RGBA8Unorm;
        }
        return cOERenderer.createTexture(str, wrapMode, z2, filterMode2, pixelFormat);
    }

    public final Texture createTexture(String base64, TexCreateInfo.WrapMode wrapMode, boolean flip, TexCreateInfo.FilterMode filterMode, TexCreateInfo.PixelFormat colorMode) {
        List emptyList;
        Intrinsics.checkNotNullParameter(base64, "base64");
        Intrinsics.checkNotNullParameter(wrapMode, "wrapMode");
        Intrinsics.checkNotNullParameter(filterMode, "filterMode");
        Intrinsics.checkNotNullParameter(colorMode, "colorMode");
        List split = new Regex(",").split(base64, 0);
        if (!split.isEmpty()) {
            ListIterator listIterator = split.listIterator(split.size());
            while (listIterator.hasPrevious()) {
                if (((String) listIterator.previous()).length() != 0) {
                    emptyList = CollectionsKt.take(split, listIterator.nextIndex() + 1);
                    break;
                }
            }
        }
        emptyList = CollectionsKt.emptyList();
        byte[] decode = Base64.decode(((String[]) emptyList.toArray(new String[0]))[1], 0);
        Intrinsics.checkNotNullExpressionValue(decode, "decode(...)");
        int length = decode.length;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPremultiplied = false;
        Unit unit = Unit.INSTANCE;
        TexCreateInfo texCreateInfo = new TexCreateInfo(BitmapFactory.decodeByteArray(decode, 0, length, options));
        texCreateInfo.setWrapMode(wrapMode);
        texCreateInfo.setFilterMode(filterMode);
        texCreateInfo.setFlipY(flip);
        texCreateInfo.setPixelFormat(colorMode);
        return new Texture(getEngine(), texCreateInfo);
    }

    public static /* synthetic */ Texture createTexture$default(COERenderer cOERenderer, ByteBuffer byteBuffer, TexCreateInfo.WrapMode wrapMode, boolean z, String str, TexCreateInfo.FilterMode filterMode, TexCreateInfo.PixelFormat pixelFormat, int i, Object obj) {
        if ((i & 4) != 0) {
            z = true;
        }
        boolean z2 = z;
        if ((i & 8) != 0) {
            str = "";
        }
        String str2 = str;
        if ((i & 16) != 0) {
            filterMode = TexCreateInfo.FilterMode.NEAREST;
        }
        TexCreateInfo.FilterMode filterMode2 = filterMode;
        if ((i & 32) != 0) {
            pixelFormat = TexCreateInfo.PixelFormat.RGBA8Unorm;
        }
        return cOERenderer.createTexture(byteBuffer, wrapMode, z2, str2, filterMode2, pixelFormat);
    }

    public final Texture createTexture(ByteBuffer bytes, TexCreateInfo.WrapMode wrapMode, boolean flip, String mediaType, TexCreateInfo.FilterMode filterMode, TexCreateInfo.PixelFormat colorMode) {
        TexCreateInfo texCreateInfo;
        Intrinsics.checkNotNullParameter(bytes, "bytes");
        Intrinsics.checkNotNullParameter(wrapMode, "wrapMode");
        Intrinsics.checkNotNullParameter(mediaType, "mediaType");
        Intrinsics.checkNotNullParameter(filterMode, "filterMode");
        Intrinsics.checkNotNullParameter(colorMode, "colorMode");
        long currentTimeMillis = System.currentTimeMillis();
        Log.i("COE_LOGGER", this.TAG + "=>createTexture mediaType:" + mediaType);
        if (mediaType.contains("astc")) {
            texCreateInfo = new TexCreateInfo(bytes);
            texCreateInfo.setPixelFormat(TexCreateInfo.PixelFormat.ASTC_6x6_LDR);
        } else {
            byte[] array = bytes.array();
            int arrayOffset = bytes.arrayOffset();
            int capacity = bytes.capacity();
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPremultiplied = false;
            Unit unit = Unit.INSTANCE;
            texCreateInfo = new TexCreateInfo(BitmapFactory.decodeByteArray(array, arrayOffset, capacity, options));
        }
        texCreateInfo.setWrapMode(wrapMode);
        texCreateInfo.setFilterMode(filterMode);
        texCreateInfo.setFlipY(flip);
        texCreateInfo.setPixelFormat(colorMode);
        Texture texture = new Texture(getEngine(), texCreateInfo);
        if (texCreateInfo.getRawBuffer() != null) {
            texCreateInfo.getRawBuffer().clear();
        }
        Log.d("COE_LOGGER", this.TAG + "=>createTexture mediaType:" + mediaType + " time:" + (System.currentTimeMillis() - currentTimeMillis));
        return texture;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void onSizeChanged(int w, int h, int oldw, int oldh) {
        ArrayList<SystemUniform> arrayList = this.iResolution;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            SystemUniform systemUniform = arrayList.get(i);
            i++;
            SystemUniform systemUniform2 = systemUniform;
            Material material = getMaterial();
            if (material != null) {
                material.setParameter(systemUniform2.getPassIndex(), systemUniform2.getUniform().getName(), Float.valueOf(w), Float.valueOf(h));
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onRenderQuit() {
        super.onRenderQuit();
        Log.d("COE_LOGGER", this.TAG + "=>onRenderQuit");
        ICOEEngineListener iCOEEngineListener = this.renderListener;
        if (iCOEEngineListener != null) {
            iCOEEngineListener.onRenderQuit();
        }
        this.renderListener = null;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void onDestroy() {
        synchronized (this) {
            try {
                Log.d("COE_LOGGER", this.TAG + "=>coeRenderer onDestroy");
                super.onDestroy();
                AbsAnimator animator = getAnimator();
                if (animator != null) {
                    animator.clear();
                }
                if (!this.cacheData) {
                    HashMap<String, PassParams[]> params = getLayer().getParams();
                    if (params != null) {
                        params.clear();
                    }
                    getLayer().setParams(null);
                }
                Unit unit = Unit.INSTANCE;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer, com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public int getID() {
        return this.layerIndex;
    }

    public final int getLayerIndex() {
        return this.layerIndex;
    }

    private final void initRenderPass() {
        StatusData statusData;
        Trace.beginSection("loadGLResources");
        long currentTimeMillis = System.currentTimeMillis();
        getNativeRenderer().setEnable(getLayer().getEnable());
        RendPass[] render = getLayer().getRender();
        int length = render.length;
        int i = 0;
        int i2 = 0;
        while (i < length) {
            RendPass rendPass = render[i];
            int i3 = i2 + 1;
            final Pass pass = new Pass(getEngine(), rendPass.getVs(), rendPass.getFs(), Boolean.TRUE, rendPass.getOrder());
            boolean z = true;
            if (i2 == getLayer().getRender().length - 1) {
                pass.setEnableBlend(getLayer().getEnableBlend());
                pass.setBlendSrcFactor(getLayer().getBlendSfactor());
                pass.setBlendDstFactor(getLayer().getBlendDfactor());
            }
            int addPass = addPass(pass);
            Set<String> keySet = rendPass.getUniforms().keySet();
            Intrinsics.checkNotNullExpressionValue(keySet, "<get-keys>(...)");
            Iterator it = keySet.iterator();
            while (it.hasNext()) {
                Uniform uniform = rendPass.getUniforms().get((String) it.next());
                if (uniform != null) {
                    Intrinsics.checkNotNull(uniform);
                    updateUniformValue(uniform, addPass);
                }
            }
            IUpdate iUpdate = new IUpdate() { // from class: com.oplus.vfxsdk.naive.parse.COERenderer$initRenderPass$1$update$1
                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndex(ChannelData channelData, String str, Object obj, int i4) {
                    IUpdate.DefaultImpls.updateValueIndex(this, channelData, str, obj, i4);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndexKey(ChannelData channelData, String str, Object obj, int i4, String str2) {
                    IUpdate.DefaultImpls.updateValueIndexKey(this, channelData, str, obj, i4, str2);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValue(String key, Object value) {
                    Intrinsics.checkNotNullParameter(key, "key");
                    Intrinsics.checkNotNullParameter(value, "value");
                    pass.setParameter(key, value);
                }
            };
            StatusAnim[] status = rendPass.getStatus();
            if (status != null) {
                int length2 = status.length;
                int i4 = 0;
                while (i4 < length2) {
                    StatusAnim statusAnim = status[i4];
                    int length3 = statusAnim.getAnims().length;
                    StatusData[] statusDataArr = new StatusData[length3];
                    int i5 = 0;
                    while (i5 < length3) {
                        Anim anim = statusAnim.getAnims()[i5];
                        boolean z2 = z;
                        long j = currentTimeMillis;
                        RendPass[] rendPassArr = render;
                        int i6 = length;
                        PathInterpolator pathInterpolator = new PathInterpolator(anim.getBezier()[0].floatValue(), anim.getBezier()[z2 ? 1 : 0].floatValue(), anim.getBezier()[2].floatValue(), anim.getBezier()[3].floatValue());
                        if (Intrinsics.areEqual(anim.getType(), "Int")) {
                            String uniformName = anim.getUniformName();
                            Object value = anim.getValue();
                            Intrinsics.checkNotNull(value, "null cannot be cast to non-null type kotlin.Int");
                            statusData = new StatusData(anim.getValue(), new ParameterInt(new Param(uniformName, (Integer) value, pathInterpolator, anim.getDuration(), 0L, null, 48, null), iUpdate));
                        } else {
                            String uniformName2 = anim.getUniformName();
                            Object value2 = anim.getValue();
                            Intrinsics.checkNotNull(value2, "null cannot be cast to non-null type kotlin.Float");
                            statusData = new StatusData(anim.getValue(), new ParameterFloat(new Param(uniformName2, (Float) value2, pathInterpolator, anim.getDuration(), 0L, null, 48, null), iUpdate));
                        }
                        statusDataArr[i5] = statusData;
                        i5++;
                        z = z2;
                        currentTimeMillis = j;
                        render = rendPassArr;
                        length = i6;
                    }
                    this.statusAnim.put(statusAnim.getName(), statusDataArr);
                    i4++;
                    currentTimeMillis = currentTimeMillis;
                }
            }
            i++;
            i2 = i3;
            currentTimeMillis = currentTimeMillis;
            render = render;
            length = length;
        }
        long j2 = currentTimeMillis;
        FileStat fileStat = StatUtil.Companion.getFileStat(this.coeData.getName());
        if (fileStat != null) {
            fileStat.setLoadGLResourceTime(fileStat.getLoadGLResourceTime() + ((int) (System.currentTimeMillis() - j2)));
        }
    }

    private final void updateUniformValue(Uniform uniform, int passIndex) {
        TexCreateInfo.WrapMode wrapMode;
        TexCreateInfo.FilterMode filterMode;
        TexCreateInfo.PixelFormat pixelFormat;
        COERenderer cOERenderer;
        Texture createTexture;
        ArrayList loadImgTime;
        ArrayList loadImgTime2;
        Material material = getMaterial();
        if (material == null) {
            return;
        }
        if (Intrinsics.areEqual(uniform.getName(), "iResolution")) {
            material.setParameter(passIndex, uniform.getName(), Float.valueOf(this.width), Float.valueOf(this.height));
            this.iResolution.add(new SystemUniform(passIndex, uniform));
            return;
        }
        if (uniform.getType() == UniformType.UseFBO) {
            RenderTexture renderTexture = this.rt.get(uniform.getName());
            if (renderTexture != null) {
                material.setParameter(passIndex, uniform.getName(), renderTexture);
                return;
            }
            return;
        }
        if (uniform.getType() == UniformType.FBO) {
            RenderTexture renderTexture2 = new RenderTexture(getEngine(), uniform.getWidth(), uniform.getHeight());
            material.setRenderTexture(renderTexture2, passIndex);
            this.rt.put(uniform.getName(), renderTexture2);
            return;
        }
        if (uniform.getType() == UniformType.Texture) {
            if (uniform.getValue() != null) {
                long currentTimeMillis = System.currentTimeMillis();
                Integer wrapMode2 = uniform.getWrapMode();
                if (wrapMode2 != null && wrapMode2.intValue() == 10497) {
                    wrapMode = TexCreateInfo.WrapMode.REPEAT;
                } else if (wrapMode2 != null && wrapMode2.intValue() == 33648) {
                    wrapMode = TexCreateInfo.WrapMode.MIRROR;
                } else if (wrapMode2 != null && wrapMode2.intValue() == 33071) {
                    wrapMode = TexCreateInfo.WrapMode.CLAMP;
                } else {
                    wrapMode = (wrapMode2 != null && wrapMode2.intValue() == 33069) ? TexCreateInfo.WrapMode.BORDER : TexCreateInfo.WrapMode.REPEAT;
                }
                TexCreateInfo.WrapMode wrapMode3 = wrapMode;
                Integer filterMode2 = uniform.getFilterMode();
                if (filterMode2 != null && filterMode2.intValue() == 9728) {
                    filterMode = TexCreateInfo.FilterMode.NEAREST;
                } else {
                    filterMode = (filterMode2 != null && filterMode2.intValue() == 9729) ? TexCreateInfo.FilterMode.LINEAR : TexCreateInfo.FilterMode.NEAREST;
                }
                TexCreateInfo.FilterMode filterMode3 = filterMode;
                Integer colorMode = uniform.getColorMode();
                if (colorMode != null && colorMode.intValue() == 32856) {
                    pixelFormat = TexCreateInfo.PixelFormat.RGBA8Unorm;
                } else if (colorMode != null && colorMode.intValue() == 34842) {
                    pixelFormat = TexCreateInfo.PixelFormat.RGBA16SFloat;
                } else {
                    pixelFormat = (colorMode != null && colorMode.intValue() == 34836) ? TexCreateInfo.PixelFormat.RGBA32SFloat : TexCreateInfo.PixelFormat.RGBA8Unorm;
                }
                TexCreateInfo.PixelFormat pixelFormat2 = pixelFormat;
                Log.i(this.TAG, "colorMode " + pixelFormat2);
                if (uniform.getValue() instanceof String) {
                    String name = uniform.getName();
                    Object value = uniform.getValue();
                    Intrinsics.checkNotNull(value, "null cannot be cast to non-null type kotlin.String");
                    material.setParameter(passIndex, name, createTexture((String) value, wrapMode3, uniform.getFlip(), filterMode3, pixelFormat2));
                    FileStat fileStat = StatUtil.Companion.getFileStat(this.coeData.getName());
                    if (fileStat == null || (loadImgTime2 = fileStat.getLoadImgTime()) == null) {
                        return;
                    }
                    loadImgTime2.add(new ImgStat(uniform.getName(), -1, uniform.getMediaType(), (int) (System.currentTimeMillis() - currentTimeMillis)));
                    return;
                }
                if (uniform.getValue() instanceof ByteBuffer) {
                    if (this.coeData.getCV() == 1) {
                        Object value2 = uniform.getValue();
                        Intrinsics.checkNotNull(value2, "null cannot be cast to non-null type java.nio.ByteBuffer");
                        byte[] array = ((ByteBuffer) value2).array();
                        Intrinsics.checkNotNullExpressionValue(array, "array(...)");
                        createTexture = createTexture(new String(array, Charsets.UTF_8), wrapMode3, uniform.getFlip(), filterMode3, pixelFormat2);
                        cOERenderer = COERenderer.this;
                    } else {
                        Object value3 = uniform.getValue();
                        Intrinsics.checkNotNull(value3, "null cannot be cast to non-null type java.nio.ByteBuffer");
                        cOERenderer = COERenderer.this;
                        createTexture = cOERenderer.createTexture((ByteBuffer) value3, wrapMode3, uniform.getFlip(), uniform.getMediaType(), filterMode3, pixelFormat2);
                    }
                    FileStat fileStat2 = StatUtil.Companion.getFileStat(cOERenderer.coeData.getName());
                    if (fileStat2 != null && (loadImgTime = fileStat2.getLoadImgTime()) != null) {
                        String name2 = uniform.getName();
                        Object value4 = uniform.getValue();
                        Intrinsics.checkNotNull(value4, "null cannot be cast to non-null type java.nio.ByteBuffer");
                        loadImgTime.add(new ImgStat(name2, ((ByteBuffer) value4).capacity(), uniform.getMediaType(), (int) (System.currentTimeMillis() - currentTimeMillis)));
                    }
                    material.setParameter(passIndex, uniform.getName(), createTexture);
                    return;
                }
                Log.e(this.TAG, "texture parse error uniformName:" + uniform.getName());
                return;
            }
            return;
        }
        if (uniform.getType() == UniformType.Color || uniform.getType() == UniformType.Vec4) {
            material.setParameter(passIndex, uniform.getName(), Float.valueOf(uniform.getX()), Float.valueOf(uniform.getY()), Float.valueOf(uniform.getZ()), Float.valueOf(uniform.getW()));
            return;
        }
        if (uniform.getType() == UniformType.Vec3) {
            material.setParameter(passIndex, uniform.getName(), Float.valueOf(uniform.getX()), Float.valueOf(uniform.getY()), Float.valueOf(uniform.getZ()));
            return;
        }
        if (uniform.getType() == UniformType.Vec2) {
            material.setParameter(passIndex, uniform.getName(), Float.valueOf(uniform.getX()), Float.valueOf(uniform.getY()));
            return;
        }
        if (uniform.getType() == UniformType.Range) {
            material.setParameter(passIndex, uniform.getName(), uniform.getValue());
            return;
        }
        if (uniform.getType() == UniformType.Float) {
            material.setParameter(passIndex, uniform.getName(), uniform.getValue());
        } else if (uniform.getType() == UniformType.Int) {
            material.setParameter(passIndex, uniform.getName(), uniform.getValue());
        } else if (uniform.getType() == UniformType.fv) {
            material.setParameter(passIndex, uniform.getName(), uniform.getValue());
        }
    }

    private final float layoutExpr(String expr, float defaultValue) {
        return expr.length() > 0 ? this.coeData.getExpressions().getValue(expr, defaultValue, defaultValue).floatValue() : defaultValue;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void onLayoutChange() {
        initTransform();
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.BaseRenderer
    public void onSurfaceChange(float width, float height) {
        if (width <= 0.0f || height <= 0.0f) {
            return;
        }
        this.layoutWidth = width;
        this.layoutHeight = height;
    }

    private final void initTransform() {
        String str;
        String str2;
        String str3;
        String str4;
        TransformData transform = getLayer().getTransform();
        if (transform != null) {
            String[] layout_expr = transform.getLayout_expr();
            if (layout_expr == null || layout_expr.length == 0) {
                this.layout[0] = transform.getLayout()[0].floatValue();
                this.layout[1] = transform.getLayout()[1].floatValue();
                this.layout[2] = transform.getLayout()[2].floatValue();
                this.layout[3] = transform.getLayout()[3].floatValue();
            } else {
                float[] fArr = this.layout;
                String[] layout_expr2 = transform.getLayout_expr();
                String str5 = "";
                if (layout_expr2 == null || (str = (String) ArraysKt.getOrNull(layout_expr2, 0)) == null) {
                    str = "";
                }
                fArr[0] = layoutExpr(str, transform.getLayout()[0].floatValue());
                float[] fArr2 = this.layout;
                String[] layout_expr3 = transform.getLayout_expr();
                if (layout_expr3 == null || (str2 = (String) ArraysKt.getOrNull(layout_expr3, 1)) == null) {
                    str2 = "";
                }
                fArr2[1] = layoutExpr(str2, transform.getLayout()[1].floatValue());
                float[] fArr3 = this.layout;
                String[] layout_expr4 = transform.getLayout_expr();
                if (layout_expr4 == null || (str3 = (String) ArraysKt.getOrNull(layout_expr4, 2)) == null) {
                    str3 = "";
                }
                fArr3[2] = layoutExpr(str3, transform.getLayout()[2].floatValue());
                float[] fArr4 = this.layout;
                String[] layout_expr5 = transform.getLayout_expr();
                if (layout_expr5 != null && (str4 = (String) ArraysKt.getOrNull(layout_expr5, 3)) != null) {
                    str5 = str4;
                }
                fArr4[3] = layoutExpr(str5, transform.getLayout()[3].floatValue());
            }
            this.scale[0] = transform.getScale()[0].floatValue();
            this.scale[1] = transform.getScale()[1].floatValue();
            this.scale[2] = transform.getScale()[2].floatValue();
            this.rotation[0] = transform.getRotate()[0].floatValue();
            this.rotation[1] = transform.getRotate()[1].floatValue();
            this.rotation[2] = transform.getRotate()[2].floatValue();
            AbsAnimator animator = getAnimator();
            Intrinsics.checkNotNull(animator, "null cannot be cast to non-null type com.oplus.vfxsdk.naive.parse.AnimatorNative");
            for (Object _oe : ((AnimatorNative) animator).getBuiltinAnimMap().entrySet()) {
                Map.Entry entry = (Map.Entry) _oe;
                String str6 = (String) entry.getKey();
                ChannelData channelData = (ChannelData) entry.getValue();
                switch (str6.hashCode()) {
                    case -192516410:
                        if (str6.equals("builtin_layout")) {
                            float[] fArr5 = this.layout;
                            channelData.setV(new float[]{fArr5[2], fArr5[3]});
                            break;
                        } else {
                            break;
                        }
                    case -7974665:
                        if (str6.equals("builtin_rotate")) {
                            float[] fArr6 = this.rotation;
                            channelData.setV(new float[]{fArr6[0], fArr6[1]});
                            break;
                        } else {
                            break;
                        }
                    case 554480174:
                        if (str6.equals("builtin_scale")) {
                            float[] fArr7 = this.scale;
                            channelData.setV(new float[]{fArr7[0], fArr7[1]});
                            break;
                        } else {
                            break;
                        }
                    case 952338482:
                        if (str6.equals("builtin_translate")) {
                            float[] fArr8 = this.layout;
                            channelData.setV(new float[]{fArr8[0], fArr8[1]});
                            break;
                        } else {
                            break;
                        }
                }
            }
        }
        updateTransform();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void updateTransform() {
        float[] fArr = this.layout;
        float f = fArr[2];
        float[] fArr2 = this.scale;
        float f2 = fArr2[0] * f;
        float f3 = this.layoutWidth;
        float f4 = f2 / f3;
        float f5 = fArr[3];
        float f6 = fArr2[1] * f5;
        float f7 = this.layoutHeight;
        float f8 = f6 / f7;
        float[] fArr3 = this.rotation;
        float f9 = fArr3[0];
        float f10 = fArr3[1];
        float f11 = fArr3[2];
        float f12 = (((fArr[0] + (f * 0.5f)) * 2.0f) / f3) - 1.0f;
        float f13 = ((((f7 - fArr[1]) - (f5 * 0.5f)) * 2.0f) / f7) - 1.0f;
        Transform transform = getNativeRenderer().getTransform();
        if (transform != null) {
            transform.setScale(f4, f8, 1.0f);
        }
        Transform transform2 = getNativeRenderer().getTransform();
        if (transform2 != null) {
            transform2.setEuler(f9, f10, f11);
        }
        Transform transform3 = getNativeRenderer().getTransform();
        if (transform3 != null) {
            transform3.setPosition(f12, f13, 0.0f);
        }
    }

    private final void initPostProcessor() {
        PostProcessorData[] postProcessor;
        PostProcessorData[] postProcessor2;
        Layer layer = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
        if ((layer != null ? layer.getPostProcessor() : null) != null) {
            Layer layer2 = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
            if (layer2 == null || (postProcessor2 = layer2.getPostProcessor()) == null || postProcessor2.length != 0) {
                getNativeRenderer().setPostProcessor(new PostProcessor(getEngine()));
                Layer layer3 = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
                if (layer3 == null || (postProcessor = layer3.getPostProcessor()) == null) {
                    return;
                }
                for (PostProcessorData postProcessorData : postProcessor) {
                    int i = 0;
                    for (Map.Entry<String, Uniform> entry : postProcessorData.getProperties().entrySet()) {
                        String key = entry.getKey();
                        Uniform value = entry.getValue();
                        updateUniformValue(value, 0);
                        if (Intrinsics.areEqual(key, "batchEnabled")) {
                            Object value2 = value.getValue();
                            Intrinsics.checkNotNull(value2, "null cannot be cast to non-null type kotlin.Int");
                            i = ((Integer) value2).intValue();
                        }
                    }
                    PostProcessor postProcessor3 = getNativeRenderer().getPostProcessor();
                    if (postProcessor3 != null) {
                        postProcessor3.setBatchEnabled(i != 0);
                    }
                    PostProcessor postProcessor4 = getNativeRenderer().getPostProcessor();
                    if (postProcessor4 != null) {
                        postProcessor4.addEffect(postProcessorData.getId(), getMaterial());
                    }
                }
            }
        }
    }

    private final void initParticle() {
        if (Intrinsics.areEqual(getLayer().getType(), "Particle")) {
            ParticleEmitter particleEmitter = new ParticleEmitter(getEngine(), getLayer().getRender()[0].getCs());
            NativeRenderer nativeRenderer = getNativeRenderer();
            if (nativeRenderer != null) {
                nativeRenderer.setParticleEmitter(particleEmitter);
            }
            getLayer().getRender()[0].getUniforms();
            for (Map.Entry<String, Uniform> entry : getLayer().getRender()[0].getUniforms().entrySet()) {
                entry.getKey();
                updateUniformValue(entry.getValue(), 0);
            }
            Effect[] effects = getLayer().getRender()[0].getEffects();
            if (effects != null) {
                for (Effect effect : effects) {
                    ParticleEffect particleEffect = new ParticleEffect(getEngine(), effect.getCs());
                    NativeRenderer nativeRenderer2 = getNativeRenderer();
                    if (nativeRenderer2 != null) {
                        nativeRenderer2.addParticleEffect(particleEffect);
                    }
                    Iterator<Map.Entry<String, Uniform>> it = effect.getUniforms().entrySet().iterator();
                    while (it.hasNext()) {
                        updateUniformValue(it.next().getValue(), 0);
                    }
                }
            }
        }
    }
}
