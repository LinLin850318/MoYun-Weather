package com.oplus.vfxsdk.common;

import com.oplus.smartenginehelper.ParserTag;
import com.oplus.weather.utils.LanguageCodeUtils;
import java.util.HashMap;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class Effect {
    private final String cs;
    private final HashMap<String, Uniform> uniforms;
    private final int value;

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ Effect copy$default(Effect effect, int i, String str, HashMap hashMap, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            i = effect.value;
        }
        if ((i2 & 2) != 0) {
            str = effect.cs;
        }
        if ((i2 & 4) != 0) {
            hashMap = effect.uniforms;
        }
        return effect.copy(i, str, hashMap);
    }

    /* renamed from: component1, reason: from getter */
    public final int getValue() {
        return this.value;
    }

    /* renamed from: component2, reason: from getter */
    public final String getCs() {
        return this.cs;
    }

    public final HashMap<String, Uniform> component3() {
        return this.uniforms;
    }

    public final Effect copy(int value, String cs, HashMap<String, Uniform> uniforms) {
        Intrinsics.checkNotNullParameter(uniforms, "uniforms");
        return new Effect(value, cs, uniforms);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Effect)) {
            return false;
        }
        Effect effect = (Effect) other;
        return this.value == effect.value && Intrinsics.areEqual(this.cs, effect.cs) && Intrinsics.areEqual(this.uniforms, effect.uniforms);
    }

    public int hashCode() {
        int hashCode = Integer.hashCode(this.value) * 31;
        String str = this.cs;
        return ((hashCode + (str == null ? 0 : str.hashCode())) * 31) + this.uniforms.hashCode();
    }

    public String toString() {
        return "Effect(value=" + this.value + ", cs=" + this.cs + ", uniforms=" + this.uniforms + ")";
    }

    public Effect(int i, String str, HashMap<String, Uniform> uniforms) {
        Intrinsics.checkNotNullParameter(uniforms, "uniforms");
        this.value = i;
        this.cs = str;
        this.uniforms = uniforms;
    }


    public final HashMap<String, Uniform> getUniforms() {
        return this.uniforms;
    }

}
