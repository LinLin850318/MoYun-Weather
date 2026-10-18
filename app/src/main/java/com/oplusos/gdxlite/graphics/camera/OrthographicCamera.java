package com.oplusos.gdxlite.graphics.camera;

import com.oplusos.gdxlite.math.Matrix4;
import com.oplusos.gdxlite.math.Vector3;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class OrthographicCamera extends Camera {
    public float zoom = 1.0f;
    public final Vector3 tmp = new Vector3();

    public OrthographicCamera(float f, float f2) {
        this.viewportWidth = f;
        this.viewportHeight = f2;
        this.near = 0.0f;
        update();
    }

    public void update() {
        update(true);
    }

    public void update(boolean z) {
        Matrix4 matrix4 = this.projection;
        float f = this.zoom;
        float f2 = this.viewportWidth;
        float f3 = this.viewportHeight;
        matrix4.setToOrtho(((-f2) * f) / 2.0f, (f2 / 2.0f) * f, (-(f3 / 2.0f)) * f, (f * f3) / 2.0f, this.near, this.far);
        Matrix4 matrix42 = this.view;
        Vector3 vector3 = this.position;
        matrix42.setToLookAt(vector3, this.tmp.set(vector3).add(this.direction), this.up);
        this.combined.set(this.projection);
        Matrix4.mul(this.combined.val, this.view.val);
        if (z) {
            this.invProjectionView.set(this.combined);
            Matrix4.inv(this.invProjectionView.val);
            this.frustum.update(this.invProjectionView);
        }
    }
}
