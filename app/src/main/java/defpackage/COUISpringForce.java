package defpackage;

import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes3.dex */
public final class COUISpringForce {
    public Float dampedFreq;
    public float finalPosition;
    public Float gammaMinus;
    public Float gammaPlus;
    public boolean initialized;
    public Float response;
    public final float STIFFNESS_HIGH = 10.0f;
    public final float STIFFNESS_MEDIUM = 1500.0f;
    public final float STIFFNESS_LOW = 200.0f;
    public final float STIFFNESS_VERY_LOW = 50.0f;
    public final float DAMPING_RATIO_HIGH_BOUNCY = 0.2f;
    public final float DAMPING_RATIO_MEDIUM_BOUNCY = 0.5f;
    public final float DAMPING_RATIO_LOW_BOUNCY = 0.75f;
    public final float DAMPING_RATIO_NO_BOUNCY = 1.0f;
    public final float VELOCITY_THRESHOLD_MULTIPLIER = 62.5f;
    public final float THRESHOLD_MULTIPLIER = 0.75f;
    public final float UNSET = Float.MAX_VALUE;
    public float valueThreshold = 0.2f;
    public float naturalFreq = (float) Math.sqrt(1500.0f);
    public float dampingRatio = 0.5f;
    public float velocityThreshold = this.valueThreshold * 62.5f;
    public final MassState massState = new MassState();

    public COUISpringForce(float f) {
        this.finalPosition = f;
    }

    public final COUISpringForce setBounce(float f) {
        this.dampingRatio = 1 - f;
        this.initialized = false;
        return this;
    }

    public final float getDampingRatio() {
        return this.dampingRatio;
    }

    public final COUISpringForce setResponse(float f) {
        this.naturalFreq = (float) Math.sqrt(Math.pow(6.283185307179586d / f, 2.0d));
        this.response = Float.valueOf(f);
        this.initialized = false;
        return this;
    }

    public final float getFinalPosition() {
        return this.finalPosition;
    }

    public final COUISpringForce setFinalPosition(float f) {
        this.finalPosition = f;
        return this;
    }

    public final boolean isAtEquilibrium(float f, float f2) {
        return Math.abs(f2) < this.velocityThreshold && Math.abs(f - getFinalPosition()) < this.valueThreshold;
    }

    public final void init() {
        if (this.initialized) {
            return;
        }
        if (this.finalPosition == this.UNSET) {
            throw new Error("Error: Final position of the spring must be set before the animation starts");
        }
        float f = this.dampingRatio;
        if (f > 1.0f) {
            float f2 = this.naturalFreq;
            float f3 = 1;
            this.gammaPlus = Float.valueOf(((-f) * f2) + (f2 * ((float) Math.sqrt((f * f) - f3))));
            float f4 = this.dampingRatio;
            float f5 = this.naturalFreq;
            this.gammaMinus = Float.valueOf(((-f4) * f5) - (f5 * ((float) Math.sqrt((f4 * f4) - f3))));
        } else if (f >= 0.0f && f < 1.0f) {
            this.dampedFreq = Float.valueOf(this.naturalFreq * ((float) Math.sqrt(1 - (f * f))));
        }
        this.initialized = true;
    }

    public final MassState updateValues(float f, float f2, float f3) {
        Pair pair;
        init();
        double d2 = f3 / 1000.0d;
        float f4 = f - this.finalPosition;
        float f5 = this.dampingRatio;
        if (f5 > 1.0f) {
            Float f6 = this.gammaMinus;
            Intrinsics.checkNotNull(f6);
            float floatValue = (f6.floatValue() * f4) - f2;
            Float f7 = this.gammaMinus;
            Intrinsics.checkNotNull(f7);
            float floatValue2 = f7.floatValue();
            Float f8 = this.gammaPlus;
            Intrinsics.checkNotNull(f8);
            float floatValue3 = f4 - (floatValue / (floatValue2 - f8.floatValue()));
            Float f9 = this.gammaMinus;
            Intrinsics.checkNotNull(f9);
            float floatValue4 = (f9.floatValue() * f4) - f2;
            Float f10 = this.gammaMinus;
            Intrinsics.checkNotNull(f10);
            float floatValue5 = f10.floatValue();
            Float f11 = this.gammaPlus;
            Intrinsics.checkNotNull(f11);
            float floatValue6 = floatValue4 / (floatValue5 - f11.floatValue());
            Intrinsics.checkNotNull(this.gammaMinus);
            double exp = floatValue3 * Math.exp(this.gammaMinus.floatValue() * d2);
            Intrinsics.checkNotNull(this.gammaPlus);
            Double valueOf = Double.valueOf(exp + (floatValue6 * Math.exp(this.gammaPlus.floatValue() * d2)));
            Float f12 = this.gammaMinus;
            Intrinsics.checkNotNull(f12);
            double floatValue7 = floatValue3 * f12.floatValue();
            Intrinsics.checkNotNull(this.gammaMinus);
            double exp2 = floatValue7 * Math.exp(this.gammaMinus.floatValue() * d2);
            Float f13 = this.gammaPlus;
            Intrinsics.checkNotNull(f13);
            double floatValue8 = floatValue6 * f13.floatValue();
            Intrinsics.checkNotNull(this.gammaPlus);
            pair = TuplesKt.to(valueOf, Double.valueOf(exp2 + (floatValue8 * Math.exp(this.gammaPlus.floatValue() * d2))));
        } else if (f5 == 1.0f) {
            double d3 = f4;
            double d4 = f2 + (this.naturalFreq * f4);
            double d5 = d3 + (d4 * d2);
            Double valueOf2 = Double.valueOf(Math.exp((-this.naturalFreq) * d2) * d5);
            double exp3 = d5 * Math.exp((-this.naturalFreq) * d2);
            float f14 = this.naturalFreq;
            pair = TuplesKt.to(valueOf2, Double.valueOf((exp3 * (-f14)) + (d4 * Math.exp((-f14) * d2))));
        } else {
            Float f15 = this.dampedFreq;
            Intrinsics.checkNotNull(f15);
            float floatValue9 = (1 / f15.floatValue()) * ((this.dampingRatio * this.naturalFreq * f4) + f2);
            double exp4 = Math.exp((-this.dampingRatio) * this.naturalFreq * d2);
            Intrinsics.checkNotNull(this.dampedFreq);
            double cos = f4 * Math.cos(f15.floatValue() * d2);
            Intrinsics.checkNotNull(this.dampedFreq);
            Double valueOf3 = Double.valueOf(exp4 * (cos + (floatValue9 * Math.sin(f15.floatValue() * d2))));
            double exp5 = Math.exp((-this.dampingRatio) * this.naturalFreq * d2);
            double d6 = (-this.dampingRatio) * this.naturalFreq * f4;
            Intrinsics.checkNotNull(this.dampedFreq);
            double cos2 = d6 * Math.cos(f15.floatValue() * d2);
            double d7 = this.dampingRatio * this.naturalFreq * floatValue9;
            Intrinsics.checkNotNull(this.dampedFreq);
            double sin = cos2 - (d7 * Math.sin(f15.floatValue() * d2));
            Float f16 = this.dampedFreq;
            Intrinsics.checkNotNull(f16);
            double floatValue10 = f16.floatValue() * floatValue9;
            Intrinsics.checkNotNull(this.dampedFreq);
            double cos3 = sin + (floatValue10 * Math.cos(f15.floatValue() * d2));
            Float f17 = this.dampedFreq;
            Intrinsics.checkNotNull(f17);
            double floatValue11 = f17.floatValue() * f4;
            Intrinsics.checkNotNull(this.dampedFreq);
            pair = TuplesKt.to(valueOf3, Double.valueOf(exp5 * (cos3 - (floatValue11 * Math.sin(f15.floatValue() * d2)))));
        }
        double doubleValue = ((Number) pair.getFirst()).doubleValue();
        double doubleValue2 = ((Number) pair.getSecond()).doubleValue();
        this.massState.setMValue((float) (this.finalPosition + doubleValue));
        float f18 = (float) doubleValue2;
        this.massState.setMVelocity(f18);
        this.massState.setDone(isAtEquilibrium(((float) doubleValue) + this.finalPosition, f18));
        if (this.massState.getDone()) {
            this.massState.setMValue(this.finalPosition);
            this.massState.setMVelocity(0.0f);
        }
        return this.massState;
    }
}
