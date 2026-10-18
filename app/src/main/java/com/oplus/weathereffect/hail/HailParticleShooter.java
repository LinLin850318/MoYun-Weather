package com.oplus.weathereffect.hail;

import com.oplusos.gdxlite.math.MathUtils;
import com.oplusos.gdxlite.math.Vector2;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class HailParticleShooter {
    public float mDegreeMax;
    public float mDegreeMin;
    public float mXMax;
    public float mXMin;

    public HailParticleShooter(float f, float f2, float f3, float f4) {
        this.mDegreeMin = f;
        this.mDegreeMax = f2;
        this.mXMin = f3;
        this.mXMax = f4;
    }

    public void addParticles(HailParticlesSystem hailParticlesSystem, int i, float f, float f2) {
        if (hailParticlesSystem == null) {
            return;
        }
        for (int i2 = 0; i2 < i; i2++) {
            float random = MathUtils.random(this.mXMin, this.mXMax);
            Vector2 scl = new Vector2(0.0f, -1.0f).rotate(MathUtils.random(this.mDegreeMin, this.mDegreeMax)).scl(MathUtils.random(9.0f, 11.0f));
            scl.scl(f, f2);
            hailParticlesSystem.addParticle(new Vector2(random, 1.0f), scl);
        }
    }
}
