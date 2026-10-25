package com.oplus.vfxsdk.common;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

import android.animation.TimeInterpolator;
import android.util.Log;
import android.view.animation.PathInterpolator;
import com.oplus.vfxsdk.common.AbsAnimator;
import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.api.ILinkProxy;
import com.oplus.vfxsdk.common.parameter.AbsParameter;
import com.oplus.vfxsdk.common.parameter.ICallback;
import com.oplus.vfxsdk.common.parameter.IParameter;
import com.oplus.vfxsdk.common.parameter.IPop;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import com.oplus.vfxsdk.common.parameter.Param;
import com.oplus.vfxsdk.common.parameter.ParameterFloat;
import com.oplus.vfxsdk.common.parameter.ParameterFloatArray;
import com.oplus.vfxsdk.common.parameter.ParameterInt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IndexedValue;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Reflection;
import kotlin.sequences.SequencesKt;

/* loaded from: classes.dex */
public abstract class AbsAnimator implements IAnimator {
    public static final Companion Companion = new Companion(null);
    public static final String TAG = "VFX:AbsAnimator";
    public final AnimatorHandler animatorHandler;
    public HashMap animatorMap;
    public AnimatorType animatorType;
    public final COEData coeData;
    public ArrayList defaultPassParam;
    public ILinkProxy iLinkProxy;
    public final int layerIndex;
    public int parameterCount;
    public int stateAnimatorStartedCount;
    public HashMap uniformMapList;

    /* loaded from: classes4.dex */
    public /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;

        static {
            int[] iArr = new int[UniformType.values().length];
            try {
                iArr[UniformType.UseFBO.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                iArr[UniformType.FBO.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                iArr[UniformType.Texture.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                iArr[UniformType.Color.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                iArr[UniformType.Vec4.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                iArr[UniformType.Vec3.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                iArr[UniformType.Vec2.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                iArr[UniformType.Range.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                iArr[UniformType.Float.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            try {
                iArr[UniformType.Int.ordinal()] = 10;
            } catch (NoSuchFieldError unused10) {
            }
            $EnumSwitchMapping$0 = iArr;
        }
    }

    public AbsAnimator(COEData coeData, int i) {
        Intrinsics.checkNotNullParameter(coeData, "coeData");
        this.coeData = coeData;
        this.layerIndex = i;
        this.animatorType = AnimatorType.Animator;
        this.animatorMap = new HashMap();
        this.uniformMapList = new HashMap();
        this.animatorHandler = new AnimatorHandler();
    }

    public final ArrayList getDefaultPassParam() {
        return this.defaultPassParam;
    }

    public final int getStateAnimatorStartedCount() {
        return this.stateAnimatorStartedCount;
    }

    public final AnimatorHandler getAnimatorHandler() {
        return this.animatorHandler;
    }

    /* loaded from: classes.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final void setAnimLineUpdate(AnimLine animLine, final IParameter parameter) {
            Intrinsics.checkNotNullParameter(animLine, "animLine");
            Intrinsics.checkNotNullParameter(parameter, "parameter");
            animLine.setUpdate(new IUpdate() { // from class: com.oplus.vfxsdk.common.AbsAnimator$Companion$setAnimLineUpdate$1
                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndex(ChannelData channelData, String str, Object obj, int i) {
                    IUpdate.DefaultImpls.updateValueIndex(this, channelData, str, obj, i);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValueIndexKey(ChannelData channelData, String str, Object obj, int i, String str2) {
                    IUpdate.DefaultImpls.updateValueIndexKey(this, channelData, str, obj, i, str2);
                }

                @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                public void updateValue(String key, Object value) {
                    Intrinsics.checkNotNullParameter(key, "key");
                    Intrinsics.checkNotNullParameter(value, "value");
                    IParameter iParameter = parameter;
                    if (iParameter instanceof ParameterFloat) {
                        ((ParameterFloat) iParameter).updateValue((Float) value);
                    } else if (iParameter instanceof ParameterInt) {
                        ((ParameterInt) iParameter).updateValue((Integer) value);
                    }
                }
            });
        }

        public final void setAnimLinePop(AnimLine animLine, final IParameter parameter) {
            Intrinsics.checkNotNullParameter(animLine, "animLine");
            Intrinsics.checkNotNullParameter(parameter, "parameter");
            animLine.setPop(new IPop() { // from class: com.oplus.vfxsdk.common.AbsAnimator$Companion$setAnimLinePop$1
                @Override // com.oplus.vfxsdk.common.parameter.IPop
                public Object popValue(ChannelData channelData, String key, int i) {
                    Intrinsics.checkNotNullParameter(key, "key");
                    IParameter iParameter = parameter;
                    if (iParameter instanceof ParameterFloat) {
                        return ((ParameterFloat) iParameter).getValue();
                    }
                    if (iParameter instanceof ParameterInt) {
                        return ((ParameterInt) iParameter).getValue();
                    }
                    return new Object();
                }
            });
        }
    }

    public final void clear() {
        ArrayList arrayList = this.defaultPassParam;
        if (arrayList != null) {
            arrayList.clear();
        }
        this.animatorMap.clear();
        this.uniformMapList.clear();
    }

    public void initUniformMap() {
        PostProcessorData[] postProcessor;
        RendPass[] render;
        Layer layer = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
        if (layer != null && (render = layer.getRender()) != null) {
            int length = render.length;
            int i = 0;
            int i2 = 0;
            while (i < length) {
                RendPass rendPass = render[i];
                int i3 = i2 + 1;
                HashMap hashMap = new HashMap();
                this.uniformMapList.put(Integer.valueOf(i2), hashMap);
                Set<String> keySet = rendPass.getUniforms().keySet();
                Intrinsics.checkNotNullExpressionValue(keySet, "<get-keys>(...)");
                Iterator it = keySet.iterator();
                while (it.hasNext()) {
                    Uniform uniform = rendPass.getUniforms().get((String) it.next());
                    if (uniform != null) {
                        Intrinsics.checkNotNull(uniform);
                        parseUniform(uniform, i2, hashMap);
                    }
                }
                i++;
                i2 = i3;
            }
        }
        if (layer == null || (postProcessor = layer.getPostProcessor()) == null) {
            return;
        }
        for (PostProcessorData postProcessorData : postProcessor) {
            HashMap hashMap2 = (HashMap) this.uniformMapList.get(0);
            for (Map.Entry<String, Uniform> entry : postProcessorData.getProperties().entrySet()) {
                entry.getKey();
                Uniform value = entry.getValue();
                if (hashMap2 != null) {
                    parseUniform(value, 0, hashMap2);
                }
            }
        }
    }

    public final void parseUniform(Uniform uniform, int i, HashMap hashMap) {
        ChannelData channelData = new ChannelData();
        channelData.setName(uniform.getName());
        channelData.setType(uniform.getType());
        channelData.setPassId(i);
        if (!Intrinsics.areEqual(uniform.getName(), "iResolution")) {
            switch (WhenMappings.$EnumSwitchMapping$0[uniform.getType().ordinal()]) {
                case 1:
                case 2:
                case 3:
                    break;
                case 4:
                case 5:
                    channelData.setV(new float[]{uniform.getX(), uniform.getY(), uniform.getZ(), uniform.getW()});
                    break;
                case 6:
                    channelData.setV(new float[]{uniform.getX(), uniform.getY(), uniform.getZ()});
                    break;
                case 7:
                    channelData.setV(new float[]{uniform.getX(), uniform.getY()});
                    break;
                case 8:
                    Object value = uniform.getValue();
                    Intrinsics.checkNotNull(value, "null cannot be cast to non-null type kotlin.Float");
                    channelData.setV((Float) value);
                    break;
                case 9:
                    Object value2 = uniform.getValue();
                    Intrinsics.checkNotNull(value2, "null cannot be cast to non-null type kotlin.Float");
                    channelData.setV((Float) value2);
                    break;
                case 10:
                    Object value3 = uniform.getValue();
                    Intrinsics.checkNotNull(value3, "null cannot be cast to non-null type kotlin.Int");
                    channelData.setV((Integer) value3);
                    break;
                default:
                    Log.w(TAG, "Unsupported uniform type: " + uniform.getType().name());
                    break;
            }
        }
        hashMap.put(uniform.getName(), channelData);
    }

    public final HashMap getUniformMaps() {
        return this.uniformMapList;
    }

    public static /* synthetic */ ArrayList initStateParams$default(AbsAnimator absAnimator, ICallback iCallback, TimeInterpolator timeInterpolator, long j, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: initStateParams");
        }
        if ((i & 1) != 0) {
            iCallback = null;
        }
        if ((i & 2) != 0) {
            timeInterpolator = new PathInterpolator(0.3f, 0.0f, 0.1f, 1.0f);
        }
        if ((i & 4) != 0) {
            j = 400;
        }
        return absAnimator.initStateParams(iCallback, timeInterpolator, j);
    }

    public final ArrayList initStateParams(final ICallback iCallback, TimeInterpolator timeInterpolator, long j) {
        HashMap<String, PassParams[]> params;
        PassParams[] passParamsArr;
        Iterator it;
        UniformValue[] uniformValueArr;
        int i;
        int i2;
        float floatValue;
        TimeInterpolator interpolator = timeInterpolator;
        Intrinsics.checkNotNullParameter(interpolator, "interpolator");
        this.defaultPassParam = new ArrayList();
        Layer layer = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
        if (layer != null && (params = layer.getParams()) != null && (passParamsArr = params.get("default")) != null) {
            Iterator it2 = ArraysKt.withIndex(passParamsArr).iterator();
            while (it2.hasNext()) {
                IndexedValue indexedValue = (IndexedValue) it2.next();
                final int component1 = indexedValue.component1();
                PassParams passParams = (PassParams) indexedValue.component2();
                IUpdate iUpdate = new IUpdate() { // from class: com.oplus.vfxsdk.common.AbsAnimator$initStateParams$1$1$update$1
                    @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                    public void updateValueIndex(ChannelData channelData, String str, Object obj, int i3) {
                        IUpdate.DefaultImpls.updateValueIndex(this, channelData, str, obj, i3);
                    }

                    @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                    public void updateValueIndexKey(ChannelData channelData, String str, Object obj, int i3, String str2) {
                        IUpdate.DefaultImpls.updateValueIndexKey(this, channelData, str, obj, i3, str2);
                    }

                    @Override // com.oplus.vfxsdk.common.parameter.IUpdate
                    public void updateValue(String key, Object value) {
                        Intrinsics.checkNotNullParameter(key, "key");
                        Intrinsics.checkNotNullParameter(value, "value");
                        ICallback iCallback2 = iCallback;
                        if (iCallback2 != null) {
                            iCallback2.callback(Integer.valueOf(component1), key, value);
                        }
                    }
                };
                HashMap hashMap = new HashMap();
                UniformValue[] uniformPrams = passParams.getUniformPrams();
                int length = uniformPrams.length;
                int i3 = 0;
                while (i3 < length) {
                    UniformValue uniformValue = uniformPrams[i3];
                    switch (WhenMappings.$EnumSwitchMapping$0[uniformValue.getType().ordinal()]) {
                        case 4:
                        case 5:
                        case 6:
                        case 7:
                            it = it2;
                            uniformValueArr = uniformPrams;
                            i = length;
                            i2 = i3;
                            float[] bezier = uniformValue.getBezier();
                            String name = uniformValue.getName();
                            Object[] values = uniformValue.getValues();
                            ArrayList arrayList = new ArrayList(values.length);
                            for (Object obj : values) {
                                if (obj instanceof Integer) {
                                    floatValue = ((Number) obj).intValue();
                                } else {
                                    if (!(obj instanceof Float)) {
                                        throw new IllegalArgumentException("Invalid value type for parameter " + uniformValue.getName());
                                    }
                                    floatValue = ((Number) obj).floatValue();
                                }
                                arrayList.add(Float.valueOf(floatValue));
                            }
                            hashMap.put(uniformValue.getName(), new ParameterFloatArray(new Param(name, CollectionsKt.toFloatArray(arrayList), new PathInterpolator(bezier[0], bezier[1], bezier[2], bezier[3]), j, 0L, null, 48, null), iUpdate));
                            break;
                        case 8:
                        default:
                            it = it2;
                            uniformValueArr = uniformPrams;
                            i = length;
                            i2 = i3;
                            break;
                        case 9:
                            it = it2;
                            uniformValueArr = uniformPrams;
                            i = length;
                            i2 = i3;
                            float[] bezier2 = uniformValue.getBezier();
                            String name2 = uniformValue.getName();
                            String name3 = uniformValue.getName();
                            Object obj2 = uniformValue.getValues()[0];
                            Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.Float");
                            hashMap.put(name2, new ParameterFloat(new Param(name3, (Float) obj2, new PathInterpolator(bezier2[0], bezier2[1], bezier2[2], bezier2[3]), uniformValue.getDuration(), 0L, null, 48, null), iUpdate));
                            break;
                        case 10:
                            String name4 = uniformValue.getName();
                            int i4 = length;
                            String name5 = uniformValue.getName();
                            Object obj3 = uniformValue.getValues()[0];
                            Intrinsics.checkNotNull(obj3, "null cannot be cast to non-null type kotlin.Int");
                            uniformValueArr = uniformPrams;
                            i = i4;
                            it = it2;
                            i2 = i3;
                            hashMap.put(name4, new ParameterInt(new Param(name5, (Integer) obj3, interpolator, j, 0L, null, 48, null), iUpdate));
                            break;
                    }
                    i3 = i2 + 1;
                    interpolator = timeInterpolator;
                    uniformPrams = uniformValueArr;
                    length = i;
                    it2 = it;
                }
                Iterator it3 = it2;
                this.parameterCount += hashMap.size();
                ArrayList arrayList2 = this.defaultPassParam;
                if (arrayList2 != null) {
                    arrayList2.add(hashMap);
                }
                interpolator = timeInterpolator;
                it2 = it3;
            }
        }
        return this.defaultPassParam;
    }

    public final void setLinkProxy(ILinkProxy iLinkProxy) {
        Intrinsics.checkNotNullParameter(iLinkProxy, "iLinkProxy");
        this.iLinkProxy = iLinkProxy;
    }

    public final void bindAnimLine(AnimLine animLine, IUpdate iUpdate, IPop iPop) {
        Intrinsics.checkNotNullParameter(animLine, "animLine");
        String name = animLine.getName();
        ArrayList arrayList = this.defaultPassParam;
        Iterable<IndexedValue> withIndex = arrayList != null ? CollectionsKt.withIndex(arrayList) : null;
        Intrinsics.checkNotNull(withIndex);
        boolean z = false;
        for (IndexedValue indexedValue : withIndex) {
            indexedValue.component1();
            Iterator it = ((Map) indexedValue.component2()).entrySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Map.Entry entry = (Map.Entry) it.next();
                String str = (String) entry.getKey();
                IParameter iParameter = (IParameter) entry.getValue();
                if (Intrinsics.areEqual(str, name)) {
                    Companion companion = Companion;
                    companion.setAnimLineUpdate(animLine, iParameter);
                    companion.setAnimLinePop(animLine, iParameter);
                    z = true;
                    break;
                }
            }
            if (z) {
                break;
            }
        }
        ChannelData uniformData = getUniformData(animLine.getName());
        if (uniformData != null) {
            animLine.setChannelData(uniformData);
        }
        animLine.setUpdate(iUpdate);
        animLine.setPop(iPop);
    }

    public final void initAnimator(String str, AnimatorValue animatorValue, IUpdate iUpdate, IPop iPop) {
        for (AnimLine animLine : animatorValue.getAnimLines()) {
            bindAnimLine(animLine, iUpdate, iPop);
        }
        Animator animator = new Animator(animatorValue, this.coeData.getExpressions(), this.iLinkProxy);
        animator.init();
        this.animatorMap.put(str, animator);
    }

    public static /* synthetic */ HashMap initAnimators$default(AbsAnimator absAnimator, IUpdate iUpdate, IPop iPop, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: initAnimators");
        }
        if ((i & 1) != 0) {
            iUpdate = null;
        }
        if ((i & 2) != 0) {
            iPop = null;
        }
        return absAnimator.initAnimators(iUpdate, iPop);
    }

    public HashMap initAnimators(IUpdate iUpdate, IPop iPop) {
        HashMap<String, AnimatorValue> animParams;
        Layer layer = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
        if (layer != null && (animParams = layer.getAnimParams()) != null) {
            for (Map.Entry<String, AnimatorValue> entry : animParams.entrySet()) {
                initAnimator(entry.getKey(), entry.getValue(), iUpdate, iPop);
            }
        }
        return this.animatorMap;
    }

    public final void findAnimatorByKey(String str, Function1 function1) {
        this.animatorType = AnimatorType.Animator;
        HashMap animators = getAnimators();
        if (animators == null || !animators.containsKey(str)) {
            return;
        }
        Object obj = animators.get(str);
        Intrinsics.checkNotNull(obj);
        function1.invoke(obj);
    }

    public void playAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$playAnim$1
            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.play();
            
            return Unit.INSTANCE;
        }
        });
    }

    public void pauseAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$pauseAnim$1
            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.pause();
            
            return Unit.INSTANCE;
        }
        });
    }

    public void restartAnim(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$restartAnim$1
            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.restart(true);
            
            return Unit.INSTANCE;
        }
        });
    }

    public void playAnimTo(String key, final float f) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$playAnimTo$1

            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.playTo(f);
            
            return Unit.INSTANCE;
        }
        });
    }

    public void seekAnimTo(String key, final float f) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$seekAnimTo$1

            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.seekTo(f);
            
            return Unit.INSTANCE;
        }
        });
    }

    public void seekAnimNext(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$seekAnimNext$1
            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.seekNext();
            
            return Unit.INSTANCE;
        }
        });
    }

    public void setAnimMode(String key, final Animator.AnimMode mode) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(mode, "mode");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$setAnimMode$1

            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.setMAnimMode(mode);
            
            return Unit.INSTANCE;
        }
        });
    }

    public void setAnimEndListener(String key, final Function0 cb) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(cb, "cb");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$setAnimEndListener$1

            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.setAnimEndListener(cb);
            
            return Unit.INSTANCE;
        }
        });
    }

    public void setAnimUpdateListener(String key, final Function1 cb) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(cb, "cb");
        findAnimatorByKey(key, new Function1<Animator, Unit>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$setAnimUpdateListener$1

            public final Unit invoke(Animator it) {
                Intrinsics.checkNotNullParameter(it, "it");
                it.setAnimUpdateListener(cb);
            
            return Unit.INSTANCE;
        }
        });
    }

    public HashMap getAnimators() {
        return this.animatorMap;
    }

    public HashMap getAllTrigers() {
        Layer layer;
        Layer[] layers = this.coeData.getLayers();
        if (layers == null || (layer = (Layer) ArraysKt.getOrNull(layers, this.layerIndex)) == null) {
            return null;
        }
        return layer.getParams();
    }

    public PassParams[] getTriger(String stateKey) {
        Layer layer;
        HashMap<String, PassParams[]> params;
        Intrinsics.checkNotNullParameter(stateKey, "stateKey");
        Layer[] layers = this.coeData.getLayers();
        if (layers == null || (layer = (Layer) ArraysKt.getOrNull(layers, this.layerIndex)) == null || (params = layer.getParams()) == null) {
            return null;
        }
        return params.get(stateKey);
    }

    public final void resetAnimator() {
        ArrayList arrayList = this.defaultPassParam;
        if (arrayList != null) {
            Intrinsics.checkNotNull(arrayList);
            if (!arrayList.isEmpty()) {
                HashMap animators = getAnimators();
                if (animators != null) {
                    Iterator it = animators.entrySet().iterator();
                    while (it.hasNext()) {
                        ((Animator) ((Map.Entry) it.next()).getValue()).stop();
                    }
                }
                this.animatorHandler.reset();
                return;
            }
        }
        Log.w("COE_LOGGER", "onTriger defaultPassParam is null");
    }

    public final void setParamValue(IParameter iParameter, Object[] objArr) {
        float floatValue;
        if (iParameter instanceof ParameterFloat) {
            Object obj = objArr[0];
            Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Float");
            ((ParameterFloat) iParameter).updateValue((Float) obj);
            return;
        }
        if (iParameter instanceof ParameterInt) {
            Object obj2 = objArr[0];
            Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.Int");
            ((ParameterInt) iParameter).updateValue((Integer) obj2);
            return;
        }
        if (iParameter instanceof ParameterFloatArray) {
            ParameterFloatArray parameterFloatArray = (ParameterFloatArray) iParameter;
            ArrayList arrayList = new ArrayList(objArr.length);
            for (Object obj3 : objArr) {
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

    /* loaded from: classes4.dex */
    public static final class StateAnimParam {
        public final AbsParameter defaultParameter;
        public final Object deltaValue;
        public boolean isDone;
        public final Object srcValue;
        public final UniformValue uniformValue;

        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof StateAnimParam)) {
                return false;
            }
            StateAnimParam stateAnimParam = (StateAnimParam) obj;
            return Intrinsics.areEqual(this.defaultParameter, stateAnimParam.defaultParameter) && Intrinsics.areEqual(this.uniformValue, stateAnimParam.uniformValue) && Intrinsics.areEqual(this.srcValue, stateAnimParam.srcValue) && Intrinsics.areEqual(this.deltaValue, stateAnimParam.deltaValue) && this.isDone == stateAnimParam.isDone;
        }

        /* JADX WARN: Multi-variable type inference failed */
        public int hashCode() {
            int hashCode = ((this.defaultParameter.hashCode() * 31) + this.uniformValue.hashCode()) * 31;
            Object obj = this.srcValue;
            int hashCode2 = (hashCode + (obj == null ? 0 : obj.hashCode())) * 31;
            Object obj2 = this.deltaValue;
            int hashCode3 = (hashCode2 + (obj2 != null ? obj2.hashCode() : 0)) * 31;
            boolean z = this.isDone;
        int i = z ? 1 : 0;
            return hashCode3 + i;
        }

        public String toString() {
            return "StateAnimParam(defaultParameter=" + this.defaultParameter + ", uniformValue=" + this.uniformValue + ", srcValue=" + this.srcValue + ", deltaValue=" + this.deltaValue + ", isDone=" + this.isDone + ")";
        }

        public StateAnimParam(AbsParameter defaultParameter, UniformValue uniformValue, Object obj, Object obj2, boolean z) {
            Intrinsics.checkNotNullParameter(defaultParameter, "defaultParameter");
            Intrinsics.checkNotNullParameter(uniformValue, "uniformValue");
            this.defaultParameter = defaultParameter;
            this.uniformValue = uniformValue;
            this.srcValue = obj;
            this.deltaValue = obj2;
            this.isDone = z;
        }

        public final AbsParameter getDefaultParameter() {
            return this.defaultParameter;
        }

        public final Object getDeltaValue() {
            return this.deltaValue;
        }

        public final Object getSrcValue() {
            return this.srcValue;
        }

        public final UniformValue getUniformValue() {
            return this.uniformValue;
        }

        public final boolean isDone() {
            return this.isDone;
        }

        public final void setDone(boolean z) {
            this.isDone = z;
        }
    }

    public final boolean equalValue(IParameter param, UniformValue target) {
        Intrinsics.checkNotNullParameter(param, "param");
        Intrinsics.checkNotNullParameter(target, "target");
        Object[] values = target.getValues();
        if (param instanceof ParameterFloat) {
            if (values.length == 0) {
                return false;
            }
            Object obj = values[0];
            return (obj instanceof Number) && ((Number) ((ParameterFloat) param).getValue()).floatValue() == ((Number) obj).floatValue();
        }
        if (param instanceof ParameterInt) {
            if (values.length == 0) {
                return false;
            }
            Object obj2 = values[0];
            return (obj2 instanceof Number) && ((Number) ((ParameterInt) param).getValue()).intValue() == ((Number) obj2).intValue();
        }
        if (!(param instanceof ParameterFloatArray)) {
            return false;
        }
        ParameterFloatArray parameterFloatArray = (ParameterFloatArray) param;
        if (values.length != ((float[]) parameterFloatArray.getValue()).length) {
            return false;
        }
        if (values.length == 0 && ((float[]) parameterFloatArray.getValue()).length == 0) {
            return true;
        }
        try {
            int length = values.length;
            for (int i = 0; i < length; i++) {
                Object obj3 = values[i];
                if (!(obj3 instanceof Number)) {
                    throw new IllegalArgumentException("Unsupported type: " + Reflection.getOrCreateKotlinClass(obj3.getClass()).getSimpleName());
                }
                if (((float[]) ((ParameterFloatArray) param).getValue())[i] != ((Number) obj3).floatValue()) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            throw new IllegalArgumentException("Error converting target values: " + e.getMessage(), e);
        }
    }

    public final ArrayList traverseParam(String str) {
        HashMap<String, PassParams[]> params;
        PassParams[] passParamsArr;
        Map map;
        IParameter iParameter;
        Object calculateDelta;
        ArrayList arrayList = new ArrayList();
        Layer layer = (Layer) ArraysKt.getOrNull(this.coeData.getLayers(), this.layerIndex);
        if (layer != null && (params = layer.getParams()) != null && (passParamsArr = params.get(str)) != null) {
            for (IndexedValue indexedValue : ArraysKt.withIndex(passParamsArr)) {
                int component1 = indexedValue.component1();
                for (UniformValue uniformValue : ((PassParams) indexedValue.component2()).getUniformPrams()) {
                    ArrayList arrayList2 = this.defaultPassParam;
                    if (arrayList2 != null && (map = (Map) CollectionsKt.getOrNull(arrayList2, component1)) != null && (iParameter = (IParameter) map.get(uniformValue.getName())) != null && !equalValue(iParameter, uniformValue) && (calculateDelta = calculateDelta(iParameter.getValue(), uniformValue.getValues())) != null) {
                        Intrinsics.checkNotNull(iParameter, "null cannot be cast to non-null type com.oplus.vfxsdk.common.parameter.AbsParameter<*>");
                        arrayList.add(new StateAnimParam((AbsParameter) iParameter, uniformValue, iParameter.copyValue(), calculateDelta, false));
                    }
                }
            }
        }
        return arrayList;
    }

    public final Object calculateDelta(Object obj, Object[] objArr) {
        float floatValue;
        if (obj instanceof Integer) {
            Object obj2 = objArr[0];
            if (obj2 instanceof Integer) {
                Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.Int");
                return Integer.valueOf(((Integer) obj2).intValue() - ((Number) obj).intValue());
            }
        }
        if (obj instanceof Float) {
            Object obj3 = objArr[0];
            if (obj3 instanceof Float) {
                Intrinsics.checkNotNull(obj3, "null cannot be cast to non-null type kotlin.Float");
                return Float.valueOf(((Float) obj3).floatValue() - ((Number) obj).floatValue());
            }
        }
        if (!(obj instanceof float[])) {
            return null;
        }
        ArrayList arrayList = new ArrayList(objArr.length);
        for (Object obj4 : objArr) {
            if (obj4 instanceof Integer) {
                floatValue = ((Number) obj4).intValue();
            } else {
                if (!(obj4 instanceof Float)) {
                    throw new IllegalArgumentException("cannot convert");
                }
                floatValue = ((Number) obj4).floatValue();
            }
            arrayList.add(Float.valueOf(floatValue));
        }
        return calculateFloatArrayDelta((float[]) obj, CollectionsKt.toFloatArray(arrayList));
    }

    public final float[] calculateFloatArrayDelta(float[] fArr, float[] fArr2) {
        if (fArr.length != fArr2.length) {
            return null;
        }
        int length = fArr.length;
        float[] fArr3 = new float[length];
        for (int i = 0; i < length; i++) {
            fArr3[i] = fArr2[i] - fArr[i];
        }
        return fArr3;
    }

    public final boolean updateAnim(long j, long j2, float f, StateAnimParam stateAnimParam) {
        float interpolation;
        Object[] array;
        if (stateAnimParam.isDone()) {
            return false;
        }
        float f2 = (float) j;
        if (f2 < f) {
            return true;
        }
        float f3 = f2 - f;
        if (Intrinsics.areEqual(stateAnimParam.getUniformValue().getIpol(), "bezier")) {
            interpolation = stateAnimParam.getDefaultParameter().getParam().getInterpolator().getInterpolation(Math.min(1.0f, f3 / ((float) j2)));
        } else {
            interpolation = stateAnimParam.getDefaultParameter().getParam().getInterpolator().getInterpolation(f3);
        }
        Object srcValue = stateAnimParam.getSrcValue();
        if (srcValue instanceof Float) {
            float floatValue = ((Number) stateAnimParam.getSrcValue()).floatValue();
            Object deltaValue = stateAnimParam.getDeltaValue();
            Intrinsics.checkNotNull(deltaValue, "null cannot be cast to non-null type kotlin.Float");
            array = new Object[]{Float.valueOf(floatValue + (((Float) deltaValue).floatValue() * interpolation))};
        } else if (srcValue instanceof Integer) {
            float floatValue2 = ((Number) stateAnimParam.getSrcValue()).floatValue();
            Intrinsics.checkNotNull(stateAnimParam.getDeltaValue(), "null cannot be cast to non-null type kotlin.Int");
            array = new Object[]{Float.valueOf(floatValue2 + (((Integer) stateAnimParam.getDeltaValue()).intValue() * interpolation))};
        } else {
            if (!(srcValue instanceof float[])) {
                Object srcValue2 = stateAnimParam.getSrcValue();
                throw new IllegalArgumentException("Unsupported type: " + (srcValue2 != null ? srcValue2.getClass().getSimpleName() : null));
            }
            float[] fArr = (float[]) stateAnimParam.getSrcValue();
            ArrayList arrayList = new ArrayList(fArr.length);
            int length = fArr.length;
            int i = 0;
            int i2 = 0;
            while (i < length) {
                float f4 = fArr[i];
                Object deltaValue2 = stateAnimParam.getDeltaValue();
                Intrinsics.checkNotNull(deltaValue2, "null cannot be cast to non-null type kotlin.FloatArray");
                arrayList.add(Float.valueOf(f4 + (((float[]) deltaValue2)[i2] * interpolation)));
                i++;
                i2++;
            }
            array = arrayList.toArray(new Object[0]);
        }
        setParamValue(stateAnimParam.getDefaultParameter(), array);
        stateAnimParam.setDone(interpolation >= 1.0f);
        return interpolation < 1.0f;
    }

    public void onTriger(String stateKey, boolean z, final Function0 function0) {
        Intrinsics.checkNotNullParameter(stateKey, "stateKey");
        resetAnimator();
        final ArrayList traverseParam = traverseParam(stateKey);
        int i = 0;
        if (!z) {
            if (traverseParam.isEmpty()) {
                if (function0 != null) {
                }
                Log.w(TAG, "state:" + stateKey + " animParameters empty");
                return;
            }
            int size = traverseParam.size();
            int i2 = 0;
            while (i2 < size) {
                Object obj = traverseParam.get(i2);
                i2++;
                StateAnimParam stateAnimParam = (StateAnimParam) obj;
                if (stateAnimParam.getUniformValue().getDuration() < 10) {
                    setParamValue(stateAnimParam.getDefaultParameter(), stateAnimParam.getUniformValue().getValues());
                    stateAnimParam.setDone(true);
                } else if (Intrinsics.areEqual(stateAnimParam.getUniformValue().getIpol(), "bezier")) {
                    stateAnimParam.getDefaultParameter().getParam().setInterpolator(new PathInterpolator(stateAnimParam.getUniformValue().getBezier()[0], stateAnimParam.getUniformValue().getBezier()[1], stateAnimParam.getUniformValue().getBezier()[2], stateAnimParam.getUniformValue().getBezier()[3]));
                } else if (Intrinsics.areEqual(stateAnimParam.getUniformValue().getIpol(), "spring")) {
                    stateAnimParam.getDefaultParameter().getParam().setInterpolator(AbsAnimatorKt.createSpringAnimation(stateAnimParam.getUniformValue().getSpring()[0], stateAnimParam.getUniformValue().getSpring()[1], stateAnimParam.getUniformValue().getSpring()[2]));
                }
            }
            this.animatorHandler.registerFrameListener(new FrameListener() { // from class: com.oplus.vfxsdk.common.AbsAnimator$onTriger$3
                @Override // com.oplus.vfxsdk.common.FrameListener
                public void doFrame(long j) {
                    boolean updateAnim;
                    ArrayList arrayList = traverseParam;
                    AbsAnimator absAnimator = AbsAnimator.this;
                    int size2 = arrayList.size();
                    int i3 = 0;
                    boolean z2 = false;
                    while (i3 < size2) {
                        int i4 = i3 + 1;
                        AbsAnimator.StateAnimParam stateAnimParam2 = (AbsAnimator.StateAnimParam) arrayList.get(i3);
                        long j2 = j;
                        updateAnim = absAnimator.updateAnim(j2, stateAnimParam2.getUniformValue().getDuration(), stateAnimParam2.getUniformValue().getDelay(), stateAnimParam2);
                        z2 = updateAnim || z2;
                        j = j2;
                        i3 = i4;
                    }
                    if (z2) {
                        return;
                    }
                    AbsAnimator.this.getAnimatorHandler().stop();
                    Function0 function02 = function0;
                    if (function02 != null) {
                    }
                }
            });
            this.animatorHandler.play();
            return;
        }
        int size2 = traverseParam.size();
        while (i < size2) {
            Object obj2 = traverseParam.get(i);
            i++;
            StateAnimParam stateAnimParam2 = (StateAnimParam) obj2;
            setParamValue(stateAnimParam2.getDefaultParameter(), stateAnimParam2.getUniformValue().getValues());
        }
        if (function0 != null) {
        }
    }

    public ChannelData getUniformData(final String uniformName) {
        Intrinsics.checkNotNullParameter(uniformName, "uniformName");
        Set entrySet = this.uniformMapList.entrySet();
        Intrinsics.checkNotNullExpressionValue(entrySet, "<get-entries>(...)");
        return (ChannelData) SequencesKt.firstOrNull(SequencesKt.mapNotNull(CollectionsKt.asSequence(entrySet), new Function1<Map.Entry, ChannelData>() { // from class: com.oplus.vfxsdk.common.AbsAnimator$getUniformData$1

            @Override // kotlin.jvm.functions.Function1
            public final ChannelData invoke(Map.Entry it) {
                Intrinsics.checkNotNullParameter(it, "it");
                return (ChannelData) ((HashMap) it.getValue()).get(uniformName);
            }
        }));
    }

    public ChannelData getUniformData(int i, String uniformName) {
        Intrinsics.checkNotNullParameter(uniformName, "uniformName");
        HashMap hashMap = (HashMap) this.uniformMapList.get(Integer.valueOf(i));
        if (hashMap != null) {
            return (ChannelData) hashMap.get(uniformName);
        }
        return null;
    }
}
