package com.oplusos.gdxlite.graphics.camera;

import com.oplusos.gdxlite.math.Matrix4;
import com.oplusos.gdxlite.math.Vector3;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class PerspectiveCamera extends Camera {
    public float fieldOfView;
    public final Vector3 tmp = new Vector3();

    public PerspectiveCamera(float f, float f2, float f3) {
        this.fieldOfView = 67.0f;
        this.fieldOfView = f;
        this.viewportWidth = f2;
        this.viewportHeight = f3;
        update();
    }

    public void update() {
        update(true);
    }

    public void update(boolean z) {
        this.projection.setToProjection(Math.abs(this.near), Math.abs(this.far), this.fieldOfView, this.viewportWidth / this.viewportHeight);
        Matrix4 matrix4 = this.view;
        Vector3 vector3 = this.position;
        matrix4.setToLookAt(vector3, this.tmp.set(vector3).add(this.direction), this.up);
        this.combined.set(this.projection);
        Matrix4.mul(this.combined.val, this.view.val);
        if (z) {
            this.invProjectionView.set(this.combined);
            Matrix4.inv(this.invProjectionView.val);
            this.frustum.update(this.invProjectionView);
        }
    }
}
