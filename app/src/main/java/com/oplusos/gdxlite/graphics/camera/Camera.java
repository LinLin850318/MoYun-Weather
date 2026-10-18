package com.oplusos.gdxlite.graphics.camera;

import com.oplusos.gdxlite.math.Frustum;
import com.oplusos.gdxlite.math.Matrix4;
import com.oplusos.gdxlite.math.Vector3;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class Camera {
    public final Vector3 position = new Vector3();
    public final Vector3 direction = new Vector3(0.0f, 0.0f, -1.0f);
    public final Vector3 up = new Vector3(0.0f, 1.0f, 0.0f);
    public final Matrix4 projection = new Matrix4();
    public final Matrix4 view = new Matrix4();
    public final Matrix4 combined = new Matrix4();
    public final Matrix4 invProjectionView = new Matrix4();
    public float near = 1.0f;
    public float far = 100.0f;
    public float viewportWidth = 0.0f;
    public float viewportHeight = 0.0f;
    public final Frustum frustum = new Frustum();
    public final Vector3 tmpVec = new Vector3();

    public void lookAt(float f, float f2, float f3) {
        this.tmpVec.set(f, f2, f3).sub(this.position).nor();
        if (this.tmpVec.isZero()) {
            return;
        }
        float dot = this.tmpVec.dot(this.up);
        if (Math.abs(dot - 1.0f) < 1.0E-9f) {
            this.up.set(this.direction).scl(-1.0f);
        } else if (Math.abs(dot + 1.0f) < 1.0E-9f) {
            this.up.set(this.direction);
        }
        this.direction.set(this.tmpVec);
        normalizeUp();
    }

    public void lookAt(Vector3 vector3) {
        lookAt(vector3.x, vector3.y, vector3.z);
    }

    public void normalizeUp() {
        this.tmpVec.set(this.direction).crs(this.up).nor();
        this.up.set(this.tmpVec).crs(this.direction).nor();
    }
}
