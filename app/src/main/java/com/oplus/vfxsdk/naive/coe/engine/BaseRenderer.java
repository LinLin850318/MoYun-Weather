package com.oplus.vfxsdk.naive.coe.engine;

import com.oplus.smartenginehelper.ParserTag;
import com.oplus.vfxsdk.common.AbsAnimator;
import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.ChannelData;
import com.oplus.vfxsdk.common.IAnimator;
import com.oplus.vfxsdk.common.Layer;
import com.oplus.vfxsdk.common.PassParams;
import com.oplus.vfxsdk.naive.coe.api.IUpdate;
import com.oplus.vfxsdk.naive.coe.engine.Event.Event;
import com.oplus.weather.service.room.entities.AirQuality;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import kotlin.Deprecated;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public class BaseRenderer implements NativeCallback, IAnimator {
    public static final String TAG = "BaseRenderer";
    private AbsAnimator animator;
    private int blendDstFactor;
    private boolean blendEnable;
    private int blendSrcFactor;
    private boolean enable;
    private final NativeEngine engine;
    public Layer layer;
    private int layerOrder;
    private NativeRenderer nativeRenderer;
    private ArrayList<RenderPass> passList;
    private int sortingOrder;
    private final ArrayList<IUpdate> updateListenerArray;

    @Deprecated(message = "RenderPass is deprecated, use Pass instead")
    public static /* synthetic */ void getPassList$annotations() {
    }

    public List<String> getAllTrigerState() {
        return null;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public int getID() {
        return 0;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimEnd(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimStart(String key) {
        Intrinsics.checkNotNullParameter(key, "key");
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onAnimUpdate(String key, double time, float... values) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(values, "values");
    }

    public void onDestroy() {
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onEvent(Event evt) {
    }

    public void onLayoutChange() {
    }

    public void onSizeChanged(int w, int h, int oldw, int oldh) {
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onStart() {
    }

    public void onSurfaceChange(float width, float height) {
    }

    public BaseRenderer(NativeEngine engine, int i) {
        Intrinsics.checkNotNullParameter(engine, "engine");
        this.engine = engine;
        this.sortingOrder = i;
        this.updateListenerArray = new ArrayList<>();
        this.nativeRenderer = new NativeRenderer(engine, this.sortingOrder);
        this.passList = new ArrayList<>();
        this.enable = true;
        this.blendSrcFactor = 770;
        this.blendDstFactor = 771;
    }

    public HashMap<String, PassParams[]> getAllTrigers() {
        return IAnimator.DefaultImpls.getAllTrigers(this);
    }

    public HashMap<String, Animator> getAnimators() {
        return IAnimator.DefaultImpls.getAnimators(this);
    }

    public PassParams[] getTriger(String str) {
        return IAnimator.DefaultImpls.getTriger(this, str);
    }

    public void onTriger(String str, boolean z, Function0 function0) {
        IAnimator.DefaultImpls.onTriger(this, str, z, function0);
    }

    public void pauseAnim(String str) {
        IAnimator.DefaultImpls.pauseAnim(this, str);
    }

    public void playAnim(String str) {
        IAnimator.DefaultImpls.playAnim(this, str);
    }

    public void playAnimTo(String str, float f) {
        IAnimator.DefaultImpls.playAnimTo(this, str, f);
    }

    public void restartAnim(String str) {
        IAnimator.DefaultImpls.restartAnim(this, str);
    }

    public void seekAnimNext(String str) {
        IAnimator.DefaultImpls.seekAnimNext(this, str);
    }

    public void seekAnimTo(String str, float f) {
        IAnimator.DefaultImpls.seekAnimTo(this, str, f);
    }

    public void setAnimEndListener(String str, Function0 function0) {
        IAnimator.DefaultImpls.setAnimEndListener(this, str, function0);
    }

    public void setAnimMode(String str, Animator.AnimMode animMode) {
        IAnimator.DefaultImpls.setAnimMode(this, str, animMode);
    }

    public void setAnimUpdateListener(String str, Function1 function1) {
        IAnimator.DefaultImpls.setAnimUpdateListener(this, str, function1);
    }

    public final NativeEngine getEngine() {
        return this.engine;
    }

    public final int getSortingOrder() {
        return this.sortingOrder;
    }

    public final void setSortingOrder(int i) {
        this.sortingOrder = i;
    }

    public final NativeRenderer getNativeRenderer() {
        return this.nativeRenderer;
    }

    public final void setNativeRenderer(NativeRenderer nativeRenderer) {
        Intrinsics.checkNotNullParameter(nativeRenderer, "<set-?>");
        this.nativeRenderer = nativeRenderer;
    }

    public final ArrayList<RenderPass> getPassList() {
        return this.passList;
    }

    public final void setPassList(ArrayList<RenderPass> arrayList) {
        Intrinsics.checkNotNullParameter(arrayList, "<set-?>");
        this.passList = arrayList;
    }

    @Override // com.oplus.vfxsdk.common.IAnimator
    public AbsAnimator getAnimator() {
        return this.animator;
    }

    public void setAnimator(AbsAnimator absAnimator) {
        this.animator = absAnimator;
    }

    public final Layer getLayer() {
        Layer layer = this.layer;
        if (layer != null) {
            return layer;
        }
        Intrinsics.throwUninitializedPropertyAccessException("layer");
        return null;
    }

    public final void setLayer(Layer layer) {
        Intrinsics.checkNotNullParameter(layer, "<set-?>");
        this.layer = layer;
    }

    public final void setEnable(boolean z) {
        this.enable = z;
        this.nativeRenderer.setEnable(z);
    }

    public final boolean getEnable() {
        return this.enable;
    }

    public final void setLayerOrder(int i) {
        this.layerOrder = i;
        this.nativeRenderer.setSortingOrder(i);
    }

    public final int getLayerOrder() {
        return this.layerOrder;
    }

    public final void setBlendEnable(boolean z) {
        this.blendEnable = z;
        this.nativeRenderer.enableBlend(z);
    }

    public final boolean getBlendEnable() {
        return this.blendEnable;
    }

    public final void setBlendSrcFactor(int i) {
        this.blendSrcFactor = i;
        this.nativeRenderer.setBlendSrcFactor(i);
    }

    public final int getBlendSrcFactor() {
        return this.blendSrcFactor;
    }

    public final void setBlendDstFactor(int i) {
        this.blendDstFactor = i;
        this.nativeRenderer.setBlendDstFactor(i);
    }

    public final int getBlendDstFactor() {
        return this.blendDstFactor;
    }

    @Override // com.oplus.vfxsdk.naive.coe.engine.NativeCallback
    public void onUpdate(double time) {
        Iterator<IUpdate> it = this.updateListenerArray.iterator();
        while (it.hasNext()) {
            ((IUpdate) it.next()).onUpdate(time);
        }
    }

    public Pass getPass(int index) {
        if (this.nativeRenderer.getMaterial() == null) {
            return null;
        }
        return this.nativeRenderer.getMaterial().getPass(index);
    }

    public final int addPass(Pass pass) {
        Intrinsics.checkNotNullParameter(pass, "pass");
        if (this.nativeRenderer.getMaterial() == null) {
            return 0;
        }
        return this.nativeRenderer.getMaterial().addPass(pass);
    }

    public final void addUpdateListener(IUpdate updateListener) {
        Intrinsics.checkNotNullParameter(updateListener, "updateListener");
        if (this.updateListenerArray.contains(updateListener)) {
            return;
        }
        this.updateListenerArray.add(updateListener);
    }

    public final void removeUpdateListener(IUpdate updateListener) {
        Intrinsics.checkNotNullParameter(updateListener, "updateListener");
        if (this.updateListenerArray.contains(updateListener)) {
            this.updateListenerArray.remove(updateListener);
        }
    }

    private final ChannelData getChannelData(int passIndex, String paraName) {
        ChannelData uniformData;
        AbsAnimator animator = getAnimator();
        if (animator == null || (uniformData = animator.getUniformData(passIndex, paraName)) == null) {
            return null;
        }
        return uniformData;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public final <T> void setParameter(int passIndex, String paraName, boolean fromAnimator, T... values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        synchronized (this) {
            try {
                if (this.nativeRenderer.getMaterial() == null) {
                    return;
                }
                this.nativeRenderer.getMaterial().setParameter(passIndex, paraName, Arrays.copyOf(values, values.length));
                ChannelData channelData = getChannelData(passIndex, paraName);
                if (channelData != null) {
                    int i = 0;
                    if (values.length == 1) {
                        channelData.setV(values[0]);
                    } else {
                        Object first = values[0];
                        if (first instanceof Integer) {
                            int[] iArr = new int[values.length];
                            for (int k = 0; k < values.length; k++) {
                                iArr[k] = ((Number) values[k]).intValue();
                            }
                            channelData.setV(iArr);
                        } else if (first instanceof Float) {
                            float[] fArr = new float[values.length];
                            for (int k = 0; k < values.length; k++) {
                                fArr[k] = ((Float) values[k]).floatValue();
                            }
                            channelData.setV(fArr);
                        }
                    }
                }
                Unit unit = Unit.INSTANCE;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    public final <T> void setParameter(int index, String paraName, T... values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        synchronized (this) {
            setParameter(index, paraName, false, Arrays.copyOf(values, values.length));
            Unit unit = Unit.INSTANCE;
        }
    }

    public final <T> void setParameterCache(int index, String paraName, boolean fromAnimator, T... values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        synchronized (this) {
            this.nativeRenderer.getMaterial().setParameterCache(index, paraName, Arrays.copyOf(values, values.length));
            Unit unit = Unit.INSTANCE;
        }
    }

    public final void flush() {
        this.nativeRenderer.getMaterial().flush();
    }

    public final void updateMesh(ByteBuffer obj) {
        Intrinsics.checkNotNullParameter(obj, "obj");
        synchronized (this) {
            if (this.nativeRenderer.getMesh() == null) {
                return;
            }
            this.nativeRenderer.getMesh().updateMesh(obj);
            Unit unit = Unit.INSTANCE;
        }
    }

    public final void setMaterial(Material material) {
        Intrinsics.checkNotNullParameter(material, "material");
        this.nativeRenderer.setMaterial(material);
    }

    public final Material getMaterial() {
        return this.nativeRenderer.getMaterial();
    }

    public final void setTransform(Transform transform) {
        Intrinsics.checkNotNullParameter(transform, "transform");
        this.nativeRenderer.setTransform(transform);
    }

    public final Transform getTransform() {
        return this.nativeRenderer.getTransform();
    }

    public final void setMesh(Mesh mesh) {
        Intrinsics.checkNotNullParameter(mesh, "mesh");
        this.nativeRenderer.setMesh(mesh);
    }

    public final Mesh getMesh() {
        return this.nativeRenderer.getMesh();
    }

    public final void setPostProcessor(PostProcessor postProcessor) {
        Intrinsics.checkNotNullParameter(postProcessor, "postProcessor");
        this.nativeRenderer.setPostProcessor(postProcessor);
    }

    public final PostProcessor getPostProcessor() {
        return this.nativeRenderer.getPostProcessor();
    }

    public final void addComponent(NativeObject component) {
        Intrinsics.checkNotNullParameter(component, "component");
        this.nativeRenderer.addComponent(component);
    }

    public final void removeComponent(NativeObject component) {
        Intrinsics.checkNotNullParameter(component, "component");
        this.nativeRenderer.removeComponent(component);
    }
}
