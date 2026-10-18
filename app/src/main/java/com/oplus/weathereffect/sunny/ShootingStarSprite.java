package com.oplus.weathereffect.sunny;

import android.opengl.GLES20;
import com.oplus.weathereffect.Debugger;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.sprite.Sprite;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.math.Vector3;
import com.oplusos.gdxlite.utils.Dispose;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ShootingStarSprite extends Sprite {
    public static final Vector3 STAR0_POSITION = new Vector3(1.0f, 0.7f, 0.0f);
    public static final Vector3 STAR1_POSITION = new Vector3(1.0f, 0.73f, 0.0f);
    public static final Vector3 STAR2_POSITION = new Vector3(1.5f, 0.8f, 0.0f);
    public ShaderProgram mProgram;
    public ShootingStar mStar0;
    public ShootingStar mStar1;
    public ShootingStar mStar2;
    public float mAlpha = 1.0f;
    public float mStartTime = -10.0f;
    public int mType = 0;
    public boolean mContinueRender = false;
    public boolean mRestartShooting = false;

    public void create() {
        Debugger.d("ShootingStarSprite", "ShootingStarSprite created!");
        this.mProgram = new ShaderProgram("sunny/shootingstar.vert", "sunny/shootingstar.frag");
        GLES20.glLineWidth(4.0f);
    }

    @Override // com.oplusos.gdxlite.graphics.sprite.Sprite
    public void resize(int i, int i2) {
        super.resize(i, i2);
    }

    public void render(float f, TextureBinder textureBinder) {
        if (this.mContinueRender) {
            if (this.mStar0 == null) {
                this.mStar0 = new ShootingStar(STAR0_POSITION, 0.6f);
            }
            if (this.mStar1 == null) {
                this.mStar1 = new ShootingStar(STAR1_POSITION, 0.6f);
            }
            if (this.mStar2 == null) {
                this.mStar2 = new ShootingStar(STAR2_POSITION, 0.6f);
            }
            if (this.mRestartShooting) {
                this.mRestartShooting = false;
                this.mStartTime = f;
                this.mType = (this.mType + 1) % 2;
            }
            if (this.mContinueRender && f - this.mStartTime > 1.5f) {
                this.mContinueRender = false;
            }
            this.mProgram.begin();
            this.mProgram.setUniformf("u_start", this.mStartTime);
            this.mProgram.setUniformf("u_time", f);
            this.mProgram.setUniformf("u_dir", ShootingStar.DIR);
            this.mProgram.setUniformf("u_speed", 3.0f);
            this.mProgram.setUniformf("u_finalAlpha", this.mAlpha);
            if (this.mType == 0) {
                this.mStar0.draw(this.mProgram);
            } else {
                this.mStar1.draw(this.mProgram);
                this.mStar2.draw(this.mProgram);
            }
            this.mProgram.end();
        }
    }

    public void setAlpha(float f) {
        this.mAlpha = f;
    }

    public void shootStars() {
        Debugger.d("ShootingStarSprite", "Stars start shooting.");
        this.mRestartShooting = true;
        this.mContinueRender = true;
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Debugger.d("ShootingStarSprite", "ShootingStarSprite disposed!");
        Dispose.dispose(this.mProgram);
        Dispose.dispose(this.mStar0);
        Dispose.dispose(this.mStar1);
        Dispose.dispose(this.mStar2);
        this.mStar0 = null;
        this.mStar1 = null;
        this.mStar2 = null;
    }
}
