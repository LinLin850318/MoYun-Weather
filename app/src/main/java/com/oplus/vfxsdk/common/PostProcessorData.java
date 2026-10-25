package com.oplus.vfxsdk.common;

import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class PostProcessorData {
    private final String id;
    private final HashMap<String, Uniform> properties;

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ PostProcessorData copy$default(PostProcessorData postProcessorData, String str, HashMap hashMap, int i, Object obj) {
        if ((i & 1) != 0) {
            str = postProcessorData.id;
        }
        if ((i & 2) != 0) {
            hashMap = postProcessorData.properties;
        }
        return postProcessorData.copy(str, hashMap);
    }

    /* renamed from: component1, reason: from getter */
    public final String getId() {
        return this.id;
    }

    public final HashMap<String, Uniform> component2() {
        return this.properties;
    }

    public final PostProcessorData copy(String id, HashMap<String, Uniform> properties) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(properties, "properties");
        return new PostProcessorData(id, properties);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PostProcessorData)) {
            return false;
        }
        PostProcessorData postProcessorData = (PostProcessorData) other;
        return Intrinsics.areEqual(this.id, postProcessorData.id) && Intrinsics.areEqual(this.properties, postProcessorData.properties);
    }

    public int hashCode() {
        return (this.id.hashCode() * 31) + this.properties.hashCode();
    }

    public String toString() {
        return "PostProcessorData(id=" + this.id + ", properties=" + this.properties + ")";
    }

    public PostProcessorData(String id, HashMap<String, Uniform> properties) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(properties, "properties");
        this.id = id;
        this.properties = properties;
    }


    public final HashMap<String, Uniform> getProperties() {
        return this.properties;
    }
}
