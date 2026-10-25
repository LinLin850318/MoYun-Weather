package com.oplus.vfxsdk.common;

import java.util.Arrays;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class StatusAnim {
    private final Anim[] anims;
    private final String name;

    public static /* synthetic */ StatusAnim copy$default(StatusAnim statusAnim, String str, Anim[] animArr, int i, Object obj) {
        if ((i & 1) != 0) {
            str = statusAnim.name;
        }
        if ((i & 2) != 0) {
            animArr = statusAnim.anims;
        }
        return statusAnim.copy(str, animArr);
    }

    /* renamed from: component1, reason: from getter */
    public final String getName() {
        return this.name;
    }

    /* renamed from: component2, reason: from getter */
    public final Anim[] getAnims() {
        return this.anims;
    }

    public final StatusAnim copy(String name, Anim[] anims) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(anims, "anims");
        return new StatusAnim(name, anims);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StatusAnim)) {
            return false;
        }
        StatusAnim statusAnim = (StatusAnim) other;
        return Intrinsics.areEqual(this.name, statusAnim.name) && Intrinsics.areEqual(this.anims, statusAnim.anims);
    }

    public int hashCode() {
        return (this.name.hashCode() * 31) + Arrays.hashCode(this.anims);
    }

    public String toString() {
        return "StatusAnim(name=" + this.name + ", anims=" + Arrays.toString(this.anims) + ")";
    }

    public StatusAnim(String name, Anim[] anims) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(anims, "anims");
        this.name = name;
        this.anims = anims;
    }


}
