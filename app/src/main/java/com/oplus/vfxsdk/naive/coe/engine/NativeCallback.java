package com.oplus.vfxsdk.naive.coe.engine;

import com.oplus.vfxsdk.naive.coe.engine.Event.Event;

/* loaded from: classes.dex */
public interface NativeCallback {
    int getID();

    void onAnimEnd(String str);

    void onAnimStart(String str);

    void onAnimUpdate(String str, double d2, float... fArr);

    void onEvent(Event event);

    default void onRenderQuit() {
    }

    default void onRenderStart() {
    }

    void onStart();

    void onUpdate(double d2);
}
