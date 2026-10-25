package com.oplus.vfxsdk.common;

import com.oplus.weather.utils.LanguageCodeUtils;
import java.util.Arrays;
import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class RendPass {
    private final String cs;
    private final Effect[] effects;
    private final String fs;
    private final int order;
    private final StatusAnim[] status;
    private final HashMap<String, Uniform> uniforms;
    private final String vs;

    public static /* synthetic */ RendPass copy$default(RendPass rendPass, String str, String str2, int i, HashMap hashMap, StatusAnim[] statusAnimArr, String str3, Effect[] effectArr, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            str = rendPass.vs;
        }
        if ((i2 & 2) != 0) {
            str2 = rendPass.fs;
        }
        if ((i2 & 4) != 0) {
            i = rendPass.order;
        }
        if ((i2 & 8) != 0) {
            hashMap = rendPass.uniforms;
        }
        if ((i2 & 16) != 0) {
            statusAnimArr = rendPass.status;
        }
        if ((i2 & 32) != 0) {
            str3 = rendPass.cs;
        }
        if ((i2 & 64) != 0) {
            effectArr = rendPass.effects;
        }
        String str4 = str3;
        Effect[] effectArr2 = effectArr;
        StatusAnim[] statusAnimArr2 = statusAnimArr;
        int i3 = i;
        return rendPass.copy(str, str2, i3, hashMap, statusAnimArr2, str4, effectArr2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getVs() {
        return this.vs;
    }

    /* renamed from: component2, reason: from getter */
    public final String getFs() {
        return this.fs;
    }

    /* renamed from: component3, reason: from getter */
    public final int getOrder() {
        return this.order;
    }

    public final HashMap<String, Uniform> component4() {
        return this.uniforms;
    }

    /* renamed from: component5, reason: from getter */
    public final StatusAnim[] getStatus() {
        return this.status;
    }

    /* renamed from: component6, reason: from getter */
    public final String getCs() {
        return this.cs;
    }

    /* renamed from: component7, reason: from getter */
    public final Effect[] getEffects() {
        return this.effects;
    }

    public final RendPass copy(String vs, String fs, int order, HashMap<String, Uniform> uniforms, StatusAnim[] status, String cs, Effect[] effects) {
        Intrinsics.checkNotNullParameter(vs, "vs");
        Intrinsics.checkNotNullParameter(fs, "fs");
        Intrinsics.checkNotNullParameter(uniforms, "uniforms");
        return new RendPass(vs, fs, order, uniforms, status, cs, effects);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RendPass)) {
            return false;
        }
        RendPass rendPass = (RendPass) other;
        return Intrinsics.areEqual(this.vs, rendPass.vs) && Intrinsics.areEqual(this.fs, rendPass.fs) && this.order == rendPass.order && Intrinsics.areEqual(this.uniforms, rendPass.uniforms) && Intrinsics.areEqual(this.status, rendPass.status) && Intrinsics.areEqual(this.cs, rendPass.cs) && Intrinsics.areEqual(this.effects, rendPass.effects);
    }

    public int hashCode() {
        int hashCode = ((((((this.vs.hashCode() * 31) + this.fs.hashCode()) * 31) + Integer.hashCode(this.order)) * 31) + this.uniforms.hashCode()) * 31;
        StatusAnim[] statusAnimArr = this.status;
        int hashCode2 = (hashCode + (statusAnimArr == null ? 0 : Arrays.hashCode(statusAnimArr))) * 31;
        String str = this.cs;
        int hashCode3 = (hashCode2 + (str == null ? 0 : str.hashCode())) * 31;
        Effect[] effectArr = this.effects;
        return hashCode3 + (effectArr != null ? Arrays.hashCode(effectArr) : 0);
    }

    public String toString() {
        return "RendPass(vs=" + this.vs + ", fs=" + this.fs + ", order=" + this.order + ", uniforms=" + this.uniforms + ", status=" + Arrays.toString(this.status) + ", cs=" + this.cs + ", effects=" + Arrays.toString(this.effects) + ")";
    }

    public RendPass(String vs, String fs, int i, HashMap<String, Uniform> uniforms, StatusAnim[] statusAnimArr, String str, Effect[] effectArr) {
        Intrinsics.checkNotNullParameter(vs, "vs");
        Intrinsics.checkNotNullParameter(fs, "fs");
        Intrinsics.checkNotNullParameter(uniforms, "uniforms");
        this.vs = vs;
        this.fs = fs;
        this.order = i;
        this.uniforms = uniforms;
        this.status = statusAnimArr;
        this.cs = str;
        this.effects = effectArr;
    }

    public /* synthetic */ RendPass(String str, String str2, int i, HashMap hashMap, StatusAnim[] statusAnimArr, String str3, Effect[] effectArr, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, str2, i, hashMap, statusAnimArr, (i2 & 32) != 0 ? null : str3, effectArr);
    }




    public final HashMap<String, Uniform> getUniforms() {
        return this.uniforms;
    }



}
