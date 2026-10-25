package com.oplus.vfxsdk.naive.parse;

import android.util.Log;
import com.oplus.vfxsdk.common.Animator;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class COEAnimator {
    public final String TAG = "VFX:COEAnimator";
    public ConcurrentHashMap animatorMap = new ConcurrentHashMap();

    public final Animator getAnimByName(String name) {
        Intrinsics.checkNotNullParameter(name, "name");
        return (Animator) this.animatorMap.get(name);
    }

    public final ConcurrentHashMap getAnims() {
        return this.animatorMap;
    }

    public final void putAnim(String key, Animator animator) {
        Intrinsics.checkNotNullParameter(key, "key");
        Intrinsics.checkNotNullParameter(animator, "animator");
        Log.i(this.TAG, "putAnim:" + key);
        this.animatorMap.put(key, animator);
    }
}
