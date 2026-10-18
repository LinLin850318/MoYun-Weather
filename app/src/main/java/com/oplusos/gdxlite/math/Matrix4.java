package com.oplusos.gdxlite.math;

import android.opengl.Matrix;
import java.io.Serializable;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class Matrix4 implements Serializable {
    public final float[] val;
    public static final float[] tmp = new float[16];
    public static Quaternion quat = new Quaternion();
    public static Quaternion quat2 = new Quaternion();
    public static final Vector3 l_vez = new Vector3();
    public static final Vector3 l_vex = new Vector3();
    public static final Vector3 l_vey = new Vector3();
    public static final Vector3 tmpVec = new Vector3();
    public static final Matrix4 tmpMat = new Matrix4();
    public static final Vector3 right = new Vector3();
    public static final Vector3 tmpForward = new Vector3();
    public static final Vector3 tmpUp = new Vector3();

    public Matrix4() {
        float[] fArr = new float[16];
        this.val = fArr;
        fArr[0] = 1.0f;
        fArr[5] = 1.0f;
        fArr[10] = 1.0f;
        fArr[15] = 1.0f;
    }

    public Matrix4 set(Matrix4 matrix4) {
        return set(matrix4.val);
    }

    public Matrix4 set(float[] fArr) {
        float[] fArr2 = this.val;
        System.arraycopy(fArr, 0, fArr2, 0, fArr2.length);
        return this;
    }

    public Matrix4 set(Quaternion quaternion) {
        return set(quaternion.x, quaternion.y, quaternion.z, quaternion.w);
    }

    public Matrix4 set(float f, float f2, float f3, float f4) {
        return set(0.0f, 0.0f, 0.0f, f, f2, f3, f4);
    }

    public Matrix4 set(float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        float f8 = f4 * 2.0f;
        float f9 = f5 * 2.0f;
        float f10 = 2.0f * f6;
        float f11 = f7 * f8;
        float f12 = f7 * f9;
        float f13 = f7 * f10;
        float f14 = f8 * f4;
        float f15 = f4 * f9;
        float f16 = f4 * f10;
        float f17 = f9 * f5;
        float f18 = f5 * f10;
        float f19 = f10 * f6;
        float[] fArr = this.val;
        fArr[0] = 1.0f - (f17 + f19);
        fArr[4] = f15 - f13;
        fArr[8] = f16 + f12;
        fArr[12] = f;
        fArr[1] = f15 + f13;
        fArr[5] = 1.0f - (f19 + f14);
        fArr[9] = f18 - f11;
        fArr[13] = f2;
        fArr[2] = f16 - f12;
        fArr[6] = f18 + f11;
        fArr[10] = 1.0f - (f14 + f17);
        fArr[14] = f3;
        fArr[3] = 0.0f;
        fArr[7] = 0.0f;
        fArr[11] = 0.0f;
        fArr[15] = 1.0f;
        return this;
    }

    public Matrix4 mul(Matrix4 matrix4) {
        mul(this.val, matrix4.val);
        return this;
    }

    public Matrix4 idt() {
        float[] fArr = this.val;
        fArr[0] = 1.0f;
        fArr[4] = 0.0f;
        fArr[8] = 0.0f;
        fArr[12] = 0.0f;
        fArr[1] = 0.0f;
        fArr[5] = 1.0f;
        fArr[9] = 0.0f;
        fArr[13] = 0.0f;
        fArr[2] = 0.0f;
        fArr[6] = 0.0f;
        fArr[10] = 1.0f;
        fArr[14] = 0.0f;
        fArr[3] = 0.0f;
        fArr[7] = 0.0f;
        fArr[11] = 0.0f;
        fArr[15] = 1.0f;
        return this;
    }

    public Matrix4 setToProjection(float f, float f2, float f3, float f4) {
        idt();
        float tan = (float) (1.0d / Math.tan((f3 * 0.017453292519943295d) / 2.0d));
        float f5 = f - f2;
        float f6 = (f2 + f) / f5;
        float f7 = ((f2 * 2.0f) * f) / f5;
        float[] fArr = this.val;
        fArr[0] = tan / f4;
        fArr[1] = 0.0f;
        fArr[2] = 0.0f;
        fArr[3] = 0.0f;
        fArr[4] = 0.0f;
        fArr[5] = tan;
        fArr[6] = 0.0f;
        fArr[7] = 0.0f;
        fArr[8] = 0.0f;
        fArr[9] = 0.0f;
        fArr[10] = f6;
        fArr[11] = -1.0f;
        fArr[12] = 0.0f;
        fArr[13] = 0.0f;
        fArr[14] = f7;
        fArr[15] = 0.0f;
        return this;
    }

    public Matrix4 setToOrtho(float f, float f2, float f3, float f4, float f5, float f6) {
        idt();
        float f7 = f2 - f;
        float f8 = f4 - f3;
        float f9 = f6 - f5;
        float f10 = (-(f2 + f)) / f7;
        float f11 = (-(f4 + f3)) / f8;
        float[] fArr = this.val;
        fArr[0] = 2.0f / f7;
        fArr[1] = 0.0f;
        fArr[2] = 0.0f;
        fArr[3] = 0.0f;
        fArr[4] = 0.0f;
        fArr[5] = 2.0f / f8;
        fArr[6] = 0.0f;
        fArr[7] = 0.0f;
        fArr[8] = 0.0f;
        fArr[9] = 0.0f;
        fArr[10] = (-2.0f) / f9;
        fArr[11] = 0.0f;
        fArr[12] = f10;
        fArr[13] = f11;
        fArr[14] = (-(f6 + f5)) / f9;
        fArr[15] = 1.0f;
        return this;
    }

    public Matrix4 setToTranslation(float f, float f2, float f3) {
        idt();
        float[] fArr = this.val;
        fArr[12] = f;
        fArr[13] = f2;
        fArr[14] = f3;
        return this;
    }

    public Matrix4 setToRotation(Vector3 vector3, float f) {
        if (f == 0.0f) {
            idt();
            return this;
        }
        return set(quat.set(vector3, f));
    }

    public Matrix4 setToLookAt(Vector3 vector3, Vector3 vector32) {
        Vector3 vector33 = l_vez;
        vector33.set(vector3).nor();
        Vector3 vector34 = l_vex;
        vector34.set(vector3).nor();
        vector34.crs(vector32).nor();
        Vector3 vector35 = l_vey;
        vector35.set(vector34).crs(vector33).nor();
        idt();
        float[] fArr = this.val;
        fArr[0] = vector34.x;
        fArr[4] = vector34.y;
        fArr[8] = vector34.z;
        fArr[1] = vector35.x;
        fArr[5] = vector35.y;
        fArr[9] = vector35.z;
        fArr[2] = -vector33.x;
        fArr[6] = -vector33.y;
        fArr[10] = -vector33.z;
        return this;
    }

    public Matrix4 setToLookAt(Vector3 vector3, Vector3 vector32, Vector3 vector33) {
        Vector3 vector34 = tmpVec;
        vector34.set(vector32).sub(vector3);
        setToLookAt(vector34, vector33);
        mul(tmpMat.setToTranslation(-vector3.x, -vector3.y, -vector3.z));
        return this;
    }

    public String toString() {
        return "[" + this.val[0] + "|" + this.val[4] + "|" + this.val[8] + "|" + this.val[12] + "]\n[" + this.val[1] + "|" + this.val[5] + "|" + this.val[9] + "|" + this.val[13] + "]\n[" + this.val[2] + "|" + this.val[6] + "|" + this.val[10] + "|" + this.val[14] + "]\n[" + this.val[3] + "|" + this.val[7] + "|" + this.val[11] + "|" + this.val[15] + "]\n";
    }

    public static void mul(float[] fArr, float[] fArr2) {
        Matrix.multiplyMM(fArr, 0, (float[]) fArr.clone(), 0, fArr2, 0);
    }

    public static void prj(float[] fArr, float[] fArr2, int i) {
        float f = fArr2[i];
        float f2 = fArr[3] * f;
        int i2 = i + 1;
        float f3 = fArr2[i2];
        float f4 = f2 + (fArr[7] * f3);
        int i3 = i + 2;
        float f5 = fArr2[i3];
        float f6 = 1.0f / ((f4 + (fArr[11] * f5)) + fArr[15]);
        float f7 = ((fArr[0] * f) + (fArr[4] * f3) + (fArr[8] * f5) + fArr[12]) * f6;
        float f8 = ((fArr[1] * f) + (fArr[5] * f3) + (fArr[9] * f5) + fArr[13]) * f6;
        float f9 = ((f * fArr[2]) + (f3 * fArr[6]) + (f5 * fArr[10]) + fArr[14]) * f6;
        fArr2[i] = f7;
        fArr2[i2] = f8;
        fArr2[i3] = f9;
    }

    public static void prj(float[] fArr, float[] fArr2, int i, int i2, int i3) {
        for (int i4 = 0; i4 < i2; i4++) {
            prj(fArr, fArr2, (i3 * i4) + i);
        }
    }

    public static boolean inv(float[] fArr) {
        float det = det(fArr);
        if (det == 0.0f) {
            return false;
        }
        float f = fArr[9];
        float f2 = fArr[14];
        float f3 = fArr[7];
        float f4 = fArr[13];
        float f5 = fArr[10];
        float f6 = fArr[6];
        float f7 = fArr[11];
        float f8 = fArr[5];
        float f9 = fArr[15];
        float f10 = fArr[12];
        float f11 = fArr[8];
        float f12 = fArr[4];
        float f13 = fArr[3];
        float f14 = fArr[2];
        float f15 = fArr[1];
        float f16 = ((((((f4 * f5) * f13) - ((f * f2) * f13)) - ((f4 * f14) * f7)) + ((f15 * f2) * f7)) + ((f * f14) * f9)) - ((f15 * f5) * f9);
        float f17 = fArr[0];
        float f18 = ((((((f11 * f2) * f13) - ((f10 * f5) * f13)) + ((f10 * f14) * f7)) - ((f17 * f2) * f7)) - ((f11 * f14) * f9)) + (f17 * f5 * f9);
        float f19 = ((((((f10 * f) * f13) - ((f11 * f4) * f13)) - ((f10 * f15) * f7)) + ((f17 * f4) * f7)) + ((f11 * f15) * f9)) - ((f17 * f) * f9);
        float f20 = ((((((f8 * f2) * f13) - ((f4 * f6) * f13)) + ((f4 * f14) * f3)) - ((f15 * f2) * f3)) - ((f8 * f14) * f9)) + (f15 * f6 * f9);
        float f21 = ((((((f10 * f6) * f13) - ((f12 * f2) * f13)) - ((f10 * f14) * f3)) + ((f17 * f2) * f3)) + ((f12 * f14) * f9)) - ((f17 * f6) * f9);
        float f22 = ((((((f12 * f4) * f13) - ((f10 * f8) * f13)) + ((f10 * f15) * f3)) - ((f17 * f4) * f3)) - ((f12 * f15) * f9)) + (f17 * f8 * f9);
        float[] fArr2 = {((((((f * f2) * f3) - ((f4 * f5) * f3)) + ((f4 * f6) * f7)) - ((f8 * f2) * f7)) - ((f * f6) * f9)) + (f8 * f5 * f9), f16, f20, ((((((f * f6) * f13) - ((f8 * f5) * f13)) - ((f * f14) * f3)) + ((f15 * f5) * f3)) + ((f8 * f14) * f7)) - ((f15 * f6) * f7), ((((((f10 * f5) * f3) - ((f11 * f2) * f3)) - ((f10 * f6) * f7)) + ((f12 * f2) * f7)) + ((f11 * f6) * f9)) - ((f12 * f5) * f9), f18, f21, ((((((f12 * f5) * f13) - ((f11 * f6) * f13)) + ((f11 * f14) * f3)) - ((f17 * f5) * f3)) - ((f12 * f14) * f7)) + (f17 * f6 * f7), ((((((f11 * f4) * f3) - ((f10 * f) * f3)) + ((f10 * f8) * f7)) - ((f12 * f4) * f7)) - ((f11 * f8) * f9)) + (f12 * f * f9), f19, f22, ((((((f11 * f8) * f13) - ((f12 * f) * f13)) - ((f11 * f15) * f3)) + ((f17 * f) * f3)) + ((f12 * f15) * f7)) - ((f17 * f8) * f7), ((((((f10 * f) * f6) - ((f11 * f4) * f6)) - ((f10 * f8) * f5)) + ((f12 * f4) * f5)) + ((f11 * f8) * f2)) - ((f12 * f) * f2), ((((((f11 * f4) * f14) - ((f10 * f) * f14)) + ((f10 * f15) * f5)) - ((f17 * f4) * f5)) - ((f11 * f15) * f2)) + (f17 * f * f2), ((((((f10 * f8) * f14) - ((f12 * f4) * f14)) - ((f10 * f15) * f6)) + ((f4 * f17) * f6)) + ((f12 * f15) * f2)) - ((f17 * f8) * f2), ((((((f12 * f) * f14) - ((f11 * f8) * f14)) + ((f11 * f15) * f6)) - ((f * f17) * f6)) - ((f12 * f15) * f5)) + (f17 * f8 * f5)};
        float f23 = 1.0f / det;
        fArr[0] = fArr2[0] * f23;
        fArr[4] = fArr2[4] * f23;
        fArr[8] = fArr2[8] * f23;
        fArr[12] = fArr2[12] * f23;
        fArr[1] = fArr2[1] * f23;
        fArr[5] = fArr2[5] * f23;
        fArr[9] = fArr2[9] * f23;
        fArr[13] = fArr2[13] * f23;
        fArr[2] = fArr2[2] * f23;
        fArr[6] = fArr2[6] * f23;
        fArr[10] = fArr2[10] * f23;
        fArr[14] = fArr2[14] * f23;
        fArr[3] = fArr2[3] * f23;
        fArr[7] = fArr2[7] * f23;
        fArr[11] = fArr2[11] * f23;
        fArr[15] = fArr2[15] * f23;
        return true;
    }

    public static float det(float[] fArr) {
        float f = fArr[3];
        float f2 = fArr[6];
        float f3 = fArr[9];
        float f4 = fArr[12];
        float f5 = fArr[2];
        float f6 = fArr[7];
        float f7 = fArr[5];
        float f8 = fArr[10];
        float f9 = fArr[1];
        float f10 = fArr[11];
        float f11 = fArr[8];
        float f12 = fArr[13];
        float f13 = (((((((((f * f2) * f3) * f4) - (((f5 * f6) * f3) * f4)) - (((f * f7) * f8) * f4)) + (((f9 * f6) * f8) * f4)) + (((f5 * f7) * f10) * f4)) - (((f9 * f2) * f10) * f4)) - (((f * f2) * f11) * f12)) + (f5 * f6 * f11 * f12);
        float f14 = fArr[4];
        float f15 = fArr[0];
        float f16 = (((f13 + (((f * f14) * f8) * f12)) - (((f15 * f6) * f8) * f12)) - (((f5 * f14) * f10) * f12)) + (f15 * f2 * f10 * f12);
        float f17 = fArr[14];
        float f18 = fArr[15];
        return (((((((((((f16 + (((f * f7) * f11) * f17)) - (((f9 * f6) * f11) * f17)) - (((f * f14) * f3) * f17)) + (((f6 * f15) * f3) * f17)) + (((f9 * f14) * f10) * f17)) - (((f15 * f7) * f10) * f17)) - (((f5 * f7) * f11) * f18)) + (((f9 * f2) * f11) * f18)) + (((f5 * f14) * f3) * f18)) - (((f2 * f15) * f3) * f18)) - (((f9 * f14) * f8) * f18)) + (f15 * f7 * f8 * f18);
    }

    public Matrix4 translate(Vector3 vector3) {
        return translate(vector3.x, vector3.y, vector3.z);
    }

    public Matrix4 translate(float f, float f2, float f3) {
        float[] fArr = tmp;
        fArr[0] = 1.0f;
        fArr[4] = 0.0f;
        fArr[8] = 0.0f;
        fArr[12] = f;
        fArr[1] = 0.0f;
        fArr[5] = 1.0f;
        fArr[9] = 0.0f;
        fArr[13] = f2;
        fArr[2] = 0.0f;
        fArr[6] = 0.0f;
        fArr[10] = 1.0f;
        fArr[14] = f3;
        fArr[3] = 0.0f;
        fArr[7] = 0.0f;
        fArr[11] = 0.0f;
        fArr[15] = 1.0f;
        mul(this.val, fArr);
        return this;
    }

    public Matrix4 rotate(Vector3 vector3, float f) {
        if (f == 0.0f) {
            return this;
        }
        quat.set(vector3, f);
        return rotate(quat);
    }

    public Matrix4 rotate(Quaternion quaternion) {
        float[] fArr = tmp;
        quaternion.toMatrix(fArr);
        mul(this.val, fArr);
        return this;
    }
}
