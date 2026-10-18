package com.oplusos.gdxlite.rebound;

import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArraySet;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class Spring {
    public static int ID;
    public final PhysicsState mCurrentState;
    public double mEndValue;
    public final String mId;
    public boolean mOvershootClampingEnabled;
    public final PhysicsState mPreviousState;
    public SpringConfig mSpringConfig;
    public final BaseSpringSystem mSpringSystem;
    public double mStartValue;
    public final PhysicsState mTempState;
    public boolean mWasAtRest = true;
    public double mRestSpeedThreshold = 0.005d;
    public double mDisplacementFromRestThreshold = 0.005d;
    public CopyOnWriteArraySet mListeners = new CopyOnWriteArraySet();
    public double mTimeAccumulator = 0.0d;

    public static class PhysicsState {
        public double position;
        public double velocity;

        public PhysicsState() {
        }
    }

    public Spring(BaseSpringSystem baseSpringSystem) {
        this.mCurrentState = new PhysicsState();
        this.mPreviousState = new PhysicsState();
        this.mTempState = new PhysicsState();
        if (baseSpringSystem == null) {
            throw new IllegalArgumentException("Spring cannot be created outside of a BaseSpringSystem");
        }
        this.mSpringSystem = baseSpringSystem;
        StringBuilder sb = new StringBuilder();
        sb.append("spring:");
        int i = ID;
        ID = i + 1;
        sb.append(i);
        this.mId = sb.toString();
        setSpringConfig(SpringConfig.defaultConfig);
    }

    public void destroy() {
        this.mListeners.clear();
        this.mSpringSystem.deregisterSpring(this);
    }

    public String getId() {
        return this.mId;
    }

    public Spring setSpringConfig(SpringConfig springConfig) {
        if (springConfig == null) {
            throw new IllegalArgumentException("springConfig is required");
        }
        this.mSpringConfig = springConfig;
        return this;
    }

    public Spring setCurrentValue(double d2) {
        return setCurrentValue(d2, true);
    }

    public Spring setCurrentValue(double d2, boolean z) {
        this.mStartValue = d2;
        this.mCurrentState.position = d2;
        this.mSpringSystem.activateSpring(getId());
        Iterator it = this.mListeners.iterator();
        while (it.hasNext()) {
            ((SpringListener) it.next()).onSpringUpdate(this);
        }
        if (z) {
            setAtRest();
        }
        return this;
    }

    public double getCurrentValue() {
        return this.mCurrentState.position;
    }

    public final double getDisplacementDistanceForState(PhysicsState physicsState) {
        return Math.abs(this.mEndValue - physicsState.position);
    }

    public Spring setEndValue(double d2) {
        if (this.mEndValue != d2 || !isAtRest()) {
            this.mStartValue = getCurrentValue();
            this.mEndValue = d2;
            this.mSpringSystem.activateSpring(getId());
            Iterator it = this.mListeners.iterator();
            while (it.hasNext()) {
                ((SpringListener) it.next()).onSpringEndStateChange(this);
            }
        }
        return this;
    }

    public Spring setVelocity(double d2) {
        PhysicsState physicsState = this.mCurrentState;
        if (d2 == physicsState.velocity) {
            return this;
        }
        physicsState.velocity = d2;
        this.mSpringSystem.activateSpring(getId());
        return this;
    }

    public boolean isOvershooting() {
        if (this.mSpringConfig.tension <= 0.0d) {
            return false;
        }
        if (this.mStartValue >= this.mEndValue || getCurrentValue() <= this.mEndValue) {
            return this.mStartValue > this.mEndValue && getCurrentValue() < this.mEndValue;
        }
        return true;
    }

    public void advance(double d2) {
        double d3;
        boolean z;
        boolean z2;
        boolean isAtRest = isAtRest();
        if (isAtRest && this.mWasAtRest) {
            return;
        }
        this.mTimeAccumulator += d2 <= 0.064d ? d2 : 0.064d;
        SpringConfig springConfig = this.mSpringConfig;
        double d4 = springConfig.tension;
        double d5 = springConfig.friction;
        PhysicsState physicsState = this.mCurrentState;
        double d6 = physicsState.position;
        double d7 = physicsState.velocity;
        PhysicsState physicsState2 = this.mTempState;
        double d8 = physicsState2.position;
        double d9 = physicsState2.velocity;
        while (true) {
            d3 = this.mTimeAccumulator;
            if (d3 < 0.001d) {
                break;
            }
            double d10 = d3 - 0.001d;
            this.mTimeAccumulator = d10;
            if (d10 < 0.001d) {
                PhysicsState physicsState3 = this.mPreviousState;
                physicsState3.position = d6;
                physicsState3.velocity = d7;
            }
            double d11 = this.mEndValue;
            double d12 = ((d11 - d8) * d4) - (d5 * d7);
            double d13 = d7 + (d12 * 0.001d * 0.5d);
            double d14 = ((d11 - (((d7 * 0.001d) * 0.5d) + d6)) * d4) - (d5 * d13);
            double d15 = d7 + (d14 * 0.001d * 0.5d);
            double d16 = ((d11 - (d6 + ((d13 * 0.001d) * 0.5d))) * d4) - (d5 * d15);
            double d17 = d6 + (d15 * 0.001d);
            double d18 = d7 + (d16 * 0.001d);
            d6 += (d7 + ((d13 + d15) * 2.0d) + d18) * 0.16666666666666666d * 0.001d;
            d7 += (d12 + ((d14 + d16) * 2.0d) + (((d11 - d17) * d4) - (d5 * d18))) * 0.16666666666666666d * 0.001d;
            d8 = d17;
            d9 = d18;
        }
        PhysicsState physicsState4 = this.mTempState;
        physicsState4.position = d8;
        physicsState4.velocity = d9;
        PhysicsState physicsState5 = this.mCurrentState;
        physicsState5.position = d6;
        physicsState5.velocity = d7;
        if (d3 > 0.0d) {
            interpolate(d3 / 0.001d);
        }
        boolean z3 = true;
        if (isAtRest() || (this.mOvershootClampingEnabled && isOvershooting())) {
            if (d4 > 0.0d) {
                double d19 = this.mEndValue;
                this.mStartValue = d19;
                this.mCurrentState.position = d19;
            } else {
                double d20 = this.mCurrentState.position;
                this.mEndValue = d20;
                this.mStartValue = d20;
            }
            setVelocity(0.0d);
            z = true;
        } else {
            z = isAtRest;
        }
        if (this.mWasAtRest) {
            this.mWasAtRest = false;
            z2 = true;
        } else {
            z2 = false;
        }
        if (z) {
            this.mWasAtRest = true;
        } else {
            z3 = false;
        }
        Iterator it = this.mListeners.iterator();
        while (it.hasNext()) {
            SpringListener springListener = (SpringListener) it.next();
            if (z2) {
                springListener.onSpringActivate(this);
            }
            springListener.onSpringUpdate(this);
            if (z3) {
                springListener.onSpringAtRest(this);
            }
        }
    }

    public boolean systemShouldAdvance() {
        return (isAtRest() && wasAtRest()) ? false : true;
    }

    public boolean wasAtRest() {
        return this.mWasAtRest;
    }

    public boolean isAtRest() {
        if (Math.abs(this.mCurrentState.velocity) <= this.mRestSpeedThreshold) {
            return getDisplacementDistanceForState(this.mCurrentState) <= this.mDisplacementFromRestThreshold || this.mSpringConfig.tension == 0.0d;
        }
        return false;
    }

    public Spring setAtRest() {
        PhysicsState physicsState = this.mCurrentState;
        double d2 = physicsState.position;
        this.mEndValue = d2;
        this.mTempState.position = d2;
        physicsState.velocity = 0.0d;
        return this;
    }

    public final void interpolate(double d2) {
        PhysicsState physicsState = this.mCurrentState;
        double d3 = physicsState.position * d2;
        PhysicsState physicsState2 = this.mPreviousState;
        double d4 = 1.0d - d2;
        physicsState.position = d3 + (physicsState2.position * d4);
        physicsState.velocity = (physicsState.velocity * d2) + (physicsState2.velocity * d4);
    }

    public Spring addListener(SpringListener springListener) {
        if (springListener == null) {
            throw new IllegalArgumentException("newListener is required");
        }
        this.mListeners.add(springListener);
        return this;
    }
}
