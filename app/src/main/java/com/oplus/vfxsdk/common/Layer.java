package com.oplus.vfxsdk.common;

import java.util.Arrays;
import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class Layer {
    private HashMap<String, AnimatorValue> animParams;
    private int blendDfactor;
    private int blendSfactor;
    private boolean enable;
    private boolean enableBlend;
    private final String id;
    private final String name;
    private int order;
    private HashMap<String, PassParams[]> params;
    private PostProcessorData[] postProcessor;
    private RendPass[] render;
    private TransformData transform;
    private final String type;

    public static /* synthetic */ Layer copy$default(Layer layer, String str, String str2, String str3, TransformData transformData, PostProcessorData[] postProcessorDataArr, RendPass[] rendPassArr, HashMap hashMap, HashMap hashMap2, boolean z, boolean z2, int i, int i2, int i3, int i4, Object obj) {
        if ((i4 & 1) != 0) {
            str = layer.id;
        }
        return layer.copy(str, (i4 & 2) != 0 ? layer.name : str2, (i4 & 4) != 0 ? layer.type : str3, (i4 & 8) != 0 ? layer.transform : transformData, (i4 & 16) != 0 ? layer.postProcessor : postProcessorDataArr, (i4 & 32) != 0 ? layer.render : rendPassArr, (i4 & 64) != 0 ? layer.params : hashMap, (i4 & 128) != 0 ? layer.animParams : hashMap2, (i4 & 256) != 0 ? layer.enableBlend : z, (i4 & 512) != 0 ? layer.enable : z2, (i4 & 1024) != 0 ? layer.blendSfactor : i, (i4 & 2048) != 0 ? layer.blendDfactor : i2, (i4 & 4096) != 0 ? layer.order : i3);
    }

    /* renamed from: component1, reason: from getter */
    public final String getId() {
        return this.id;
    }

    /* renamed from: component10, reason: from getter */
    public final boolean getEnable() {
        return this.enable;
    }

    /* renamed from: component11, reason: from getter */
    public final int getBlendSfactor() {
        return this.blendSfactor;
    }

    /* renamed from: component12, reason: from getter */
    public final int getBlendDfactor() {
        return this.blendDfactor;
    }

    /* renamed from: component13, reason: from getter */
    public final int getOrder() {
        return this.order;
    }

    /* renamed from: component2, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component3, reason: from getter */
    public final String getType() {
        return this.type;
    }

    /* renamed from: component4, reason: from getter */
    public final TransformData getTransform() {
        return this.transform;
    }

    /* renamed from: component5, reason: from getter */
    public final PostProcessorData[] getPostProcessor() {
        return this.postProcessor;
    }

    /* renamed from: component6, reason: from getter */
    public final RendPass[] getRender() {
        return this.render;
    }

    public final HashMap<String, PassParams[]> component7() {
        return this.params;
    }

    public final HashMap<String, AnimatorValue> component8() {
        return this.animParams;
    }

    /* renamed from: component9, reason: from getter */
    public final boolean getEnableBlend() {
        return this.enableBlend;
    }

    public final Layer copy(String id, String name, String type, TransformData transform, PostProcessorData[] postProcessor, RendPass[] render, HashMap<String, PassParams[]> params, HashMap<String, AnimatorValue> animParams, boolean enableBlend, boolean enable, int blendSfactor, int blendDfactor, int order) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(render, "render");
        return new Layer(id, name, type, transform, postProcessor, render, params, animParams, enableBlend, enable, blendSfactor, blendDfactor, order);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Layer)) {
            return false;
        }
        Layer layer = (Layer) other;
        return Intrinsics.areEqual(this.id, layer.id) && Intrinsics.areEqual(this.name, layer.name) && Intrinsics.areEqual(this.type, layer.type) && Intrinsics.areEqual(this.transform, layer.transform) && Intrinsics.areEqual(this.postProcessor, layer.postProcessor) && Intrinsics.areEqual(this.render, layer.render) && Intrinsics.areEqual(this.params, layer.params) && Intrinsics.areEqual(this.animParams, layer.animParams) && this.enableBlend == layer.enableBlend && this.enable == layer.enable && this.blendSfactor == layer.blendSfactor && this.blendDfactor == layer.blendDfactor && this.order == layer.order;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public int hashCode() {
        int hashCode = ((((this.id.hashCode() * 31) + this.name.hashCode()) * 31) + this.type.hashCode()) * 31;
        TransformData transformData = this.transform;
        int hashCode2 = (hashCode + (transformData == null ? 0 : transformData.hashCode())) * 31;
        PostProcessorData[] postProcessorDataArr = this.postProcessor;
        int hashCode3 = (((hashCode2 + (postProcessorDataArr == null ? 0 : Arrays.hashCode(postProcessorDataArr))) * 31) + Arrays.hashCode(this.render)) * 31;
        HashMap<String, PassParams[]> hashMap = this.params;
        int hashCode4 = (hashCode3 + (hashMap == null ? 0 : hashMap.hashCode())) * 31;
        HashMap<String, AnimatorValue> hashMap2 = this.animParams;
        int hashCode5 = (hashCode4 + (hashMap2 != null ? hashMap2.hashCode() : 0)) * 31;
        boolean z = this.enableBlend;
        int i = z ? 1 : 0;
        int i2 = (hashCode5 + i) * 31;
        boolean z2 = this.enable;
        return ((((((i2 + (z2 ? 1 : z2 ? 1 : 0)) * 31) + Integer.hashCode(this.blendSfactor)) * 31) + Integer.hashCode(this.blendDfactor)) * 31) + Integer.hashCode(this.order);
    }

    public String toString() {
        return "Layer(id=" + this.id + ", name=" + this.name + ", type=" + this.type + ", transform=" + this.transform + ", postProcessor=" + Arrays.toString(this.postProcessor) + ", render=" + Arrays.toString(this.render) + ", params=" + this.params + ", animParams=" + this.animParams + ", enableBlend=" + this.enableBlend + ", enable=" + this.enable + ", blendSfactor=" + this.blendSfactor + ", blendDfactor=" + this.blendDfactor + ", order=" + this.order + ")";
    }

    public Layer(String id, String name, String type, TransformData transformData, PostProcessorData[] postProcessorDataArr, RendPass[] render, HashMap<String, PassParams[]> hashMap, HashMap<String, AnimatorValue> hashMap2, boolean z, boolean z2, int i, int i2, int i3) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(render, "render");
        this.id = id;
        this.name = name;
        this.type = type;
        this.transform = transformData;
        this.postProcessor = postProcessorDataArr;
        this.render = render;
        this.params = hashMap;
        this.animParams = hashMap2;
        this.enableBlend = z;
        this.enable = z2;
        this.blendSfactor = i;
        this.blendDfactor = i2;
        this.order = i3;
    }

    public /* synthetic */ Layer(String str, String str2, String str3, TransformData transformData, PostProcessorData[] postProcessorDataArr, RendPass[] rendPassArr, HashMap hashMap, HashMap hashMap2, boolean z, boolean z2, int i, int i2, int i3, int i4, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, str2, str3, transformData, postProcessorDataArr, rendPassArr, hashMap, hashMap2, z, (i4 & 512) != 0 ? true : z2, (i4 & 1024) != 0 ? 770 : i, (i4 & 2048) != 0 ? 771 : i2, (i4 & 4096) != 0 ? 0 : i3);
    }





    public final void setTransform(TransformData transformData) {
        this.transform = transformData;
    }


    public final void setPostProcessor(PostProcessorData[] postProcessorDataArr) {
        this.postProcessor = postProcessorDataArr;
    }


    public final void setRender(RendPass[] rendPassArr) {
        Intrinsics.checkNotNullParameter(rendPassArr, "<set-?>");
        this.render = rendPassArr;
    }

    public final HashMap<String, PassParams[]> getParams() {
        return this.params;
    }

    public final void setParams(HashMap<String, PassParams[]> hashMap) {
        this.params = hashMap;
    }

    public final HashMap<String, AnimatorValue> getAnimParams() {
        return this.animParams;
    }

    public final void setAnimParams(HashMap<String, AnimatorValue> hashMap) {
        this.animParams = hashMap;
    }


    public final void setEnableBlend(boolean z) {
        this.enableBlend = z;
    }


    public final void setEnable(boolean z) {
        this.enable = z;
    }


    public final void setBlendSfactor(int i) {
        this.blendSfactor = i;
    }


    public final void setBlendDfactor(int i) {
        this.blendDfactor = i;
    }


    public final void setOrder(int i) {
        this.order = i;
    }
}
