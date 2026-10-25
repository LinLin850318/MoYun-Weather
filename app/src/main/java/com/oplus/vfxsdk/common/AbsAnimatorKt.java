package com.oplus.vfxsdk.common;

import defpackage.COUISpringAnimation;
import defpackage.COUISpringForce;

/* loaded from: classes.dex */
public abstract class AbsAnimatorKt {
    public static final COUISpringAnimation createSpringAnimation(float f, float f2, float f3) {
        COUISpringAnimation cOUISpringAnimation = new COUISpringAnimation(null, 1, null);
        COUISpringForce cOUISpringForce = new COUISpringForce(100.0f);
        cOUISpringForce.setBounce(f);
        cOUISpringForce.setResponse(f2);
        cOUISpringAnimation.setStartVelocity(f3);
        cOUISpringAnimation.setStartValue(0.0f);
        cOUISpringAnimation.setSpring(cOUISpringForce);
        cOUISpringAnimation.start();
        return cOUISpringAnimation;
    }
}
