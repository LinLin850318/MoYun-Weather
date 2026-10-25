package defpackage;

import android.animation.TimeInterpolator;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;

/* loaded from: classes.dex */
public final class COUISpringAnimation implements TimeInterpolator {
    public float defaultStartVelocity;
    public boolean endRequested;
    public float lastTime;
    public float maxValue;
    public float minValue;
    public float pendingPosition;
    public boolean running;
    public COUISpringForce spring;
    public float value;
    public float velocity;

    public COUISpringAnimation(Float f) {
        this.spring = f != null ? new COUISpringForce(f.floatValue()) : null;
        this.pendingPosition = Float.MAX_VALUE;
        this.minValue = -3.4028235E38f;
        this.maxValue = Float.MAX_VALUE;
    }

    public /* synthetic */ COUISpringAnimation(Float f, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this((i & 1) != 0 ? null : f);
    }

    public final COUISpringAnimation setStartValue(float f) {
        this.value = f;
        return this;
    }

    public final void reStart() {
        setStartValue(0.0f);
        setStartVelocity(this.defaultStartVelocity);
        start();
    }

    public final float getValue() {
        return this.value;
    }

    public final COUISpringAnimation setSpring(COUISpringForce force) {
        Intrinsics.checkNotNullParameter(force, "force");
        this.spring = force;
        return this;
    }

    public final void start() {
        COUISpringForce cOUISpringForce = this.spring;
        if (cOUISpringForce == null) {
            throw new IllegalArgumentException("Incomplete SpringAnimation: Either final position or a spring force needs to be set.");
        }
        Intrinsics.checkNotNull(cOUISpringForce);
        float finalPosition = cOUISpringForce.getFinalPosition();
        if (finalPosition > this.maxValue) {
            throw new IllegalArgumentException("Final position of the spring cannot be greater than the max value.");
        }
        if (finalPosition < this.minValue) {
            throw new IllegalArgumentException("Final position of the spring cannot be less than the min value.");
        }
        COUISpringForce cOUISpringForce2 = this.spring;
        Intrinsics.checkNotNull(cOUISpringForce2);
        if (cOUISpringForce2.getDampingRatio() < 0.0f) {
            throw new IllegalArgumentException("Damping ratio must be non-negative");
        }
        this.running = true;
        this.lastTime = 0.0f;
        setStartValue(0.0f);
    }

    public final boolean updateValueAndVelocity(float f) {
        MassState updateValues;
        if (this.endRequested) {
            if (this.pendingPosition != Float.MAX_VALUE) {
                COUISpringForce cOUISpringForce = this.spring;
                Intrinsics.checkNotNull(cOUISpringForce);
                cOUISpringForce.setFinalPosition(this.pendingPosition);
                this.pendingPosition = Float.MAX_VALUE;
            }
            COUISpringForce cOUISpringForce2 = this.spring;
            Intrinsics.checkNotNull(cOUISpringForce2);
            this.value = cOUISpringForce2.getFinalPosition();
            this.velocity = 0.0f;
            this.endRequested = false;
            return true;
        }
        if (this.pendingPosition != Float.MAX_VALUE) {
            COUISpringForce cOUISpringForce3 = this.spring;
            Intrinsics.checkNotNull(cOUISpringForce3);
            float f2 = f / 2;
            MassState updateValues2 = cOUISpringForce3.updateValues(this.value, this.velocity, f2);
            COUISpringForce cOUISpringForce4 = this.spring;
            Intrinsics.checkNotNull(cOUISpringForce4);
            cOUISpringForce4.setFinalPosition(this.pendingPosition);
            this.pendingPosition = Float.MAX_VALUE;
            COUISpringForce cOUISpringForce5 = this.spring;
            Intrinsics.checkNotNull(cOUISpringForce5);
            updateValues = cOUISpringForce5.updateValues(updateValues2.getMValue(), updateValues2.getMVelocity(), f2);
        } else {
            COUISpringForce cOUISpringForce6 = this.spring;
            Intrinsics.checkNotNull(cOUISpringForce6);
            updateValues = cOUISpringForce6.updateValues(this.value, this.velocity, f);
        }
        this.value = RangesKt.coerceIn(updateValues.getMValue(), this.minValue, this.maxValue);
        float mVelocity = updateValues.getMVelocity();
        this.velocity = mVelocity;
        if (!isAtEquilibrium(this.value, mVelocity)) {
            return false;
        }
        COUISpringForce cOUISpringForce7 = this.spring;
        Intrinsics.checkNotNull(cOUISpringForce7);
        this.value = cOUISpringForce7.getFinalPosition();
        this.velocity = 0.0f;
        return true;
    }

    public final boolean isAtEquilibrium(float f, float f2) {
        COUISpringForce cOUISpringForce = this.spring;
        Intrinsics.checkNotNull(cOUISpringForce);
        return cOUISpringForce.isAtEquilibrium(f, f2);
    }

    public final COUISpringAnimation setStartVelocity(float f) {
        this.velocity = f;
        this.defaultStartVelocity = f;
        return this;
    }

    @Override // android.animation.TimeInterpolator
    public float getInterpolation(float f) {
        updateValueAndVelocity(f - this.lastTime);
        this.lastTime = f;
        return this.value / 100.0f;
    }
}
