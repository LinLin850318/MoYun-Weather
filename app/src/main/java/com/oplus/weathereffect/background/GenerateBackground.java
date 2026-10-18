package com.oplus.weathereffect.background;

import android.opengl.GLES20;
import android.opengl.GLES30;
import android.util.Log;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureData;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Disposable;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class GenerateBackground implements Disposable {
    public int mBufferId;
    public final String TAG = "GenerateBackground";
    public int mWidth = -1;
    public int mHeight = -1;
    public final ShaderProgram mProgram = new ShaderProgram("base.vert", "bg/gen_bg.frag");
    public final BackgroundVertices mBackground = new BackgroundVertices(true, false);

    /** 墨云 v1.9.68：ES 版本缓存。gen_bg.frag 是 #version 300 es，
     *  FBO 渐变 + glDrawBuffers 必须 ES3 上下文；ES2 下直接纯色兜底（杜绝白屏）。 */
    private static Boolean sGles3 = null;

    private static boolean isGles3() {
        if (sGles3 == null) {
            try {
                String version = GLES20.glGetString(7938 /* GL_VERSION */);
                sGles3 = version != null && version.contains("OpenGL ES 3");
            } catch (Throwable t) {
                sGles3 = false;
            }
        }
        return sGles3.booleanValue();
    }

    public GenerateBackground() {
        this.mBufferId = 0;
        int[] iArr = new int[1];
        GLES20.glGenFramebuffers(1, iArr, 0);
        this.mBufferId = iArr[0];
    }

    public void setSize(int i, int i2) {
        this.mWidth = 256;
        this.mHeight = i2;
        Log.d("GenerateBackground", "texture size: " + i + " " + i2);
    }

    public Texture createBgTexture(float[] fArr) {
        int w = Math.max(1, this.mWidth);
        int h = Math.max(1, this.mHeight);
        // 非 ES3 或渐变着色器编译失败：无法走 FBO 渐变，直接纯色兜底（绝不白屏）
        if (!isGles3() || !this.mProgram.isCompiled) {
            Log.w("GenerateBackground", "fallback solid: gles3=" + isGles3() + " shaderCompiled=" + this.mProgram.isCompiled);
            return solidColorTexture(fArr);
        }
        // 第一次尝试 FBO 渐变
        Texture texture = renderGradientTexture(fArr, w, h);
        if (texture != null) {
            return texture;
        }
        // 失败 → 重建 FBO 再试一次（彻底杜绝偶发 FBO 不完整）
        Log.w("GenerateBackground", "FBO incomplete, rebuild once");
        rebuildFrameBuffer();
        texture = renderGradientTexture(fArr, w, h);
        if (texture != null) {
            return texture;
        }
        Log.w("GenerateBackground", "FBO still incomplete, fallback solid color");
        return solidColorTexture(fArr);
    }

    private Texture renderGradientTexture(float[] fArr, int w, int h) {
        Texture texture = new Texture(TextureData.Factory.createWithFormat(PixelFormat.RGBA_8888, w, h));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        GLES20.glBindFramebuffer(36160, this.mBufferId);
        GLES20.glFramebufferTexture2D(36009, 36064, 3553, texture.getHandle(), 0);
        GLES30.glDrawBuffers(1, new int[]{36064}, 0);
        if (GLES20.glCheckFramebufferStatus(36160) != 36053) {
            Log.e("GenerateBackground", "Framebuffer error code: " + GLES20.glCheckFramebufferStatus(36160) + " - " + GLES20.glGetError() + " buffer id:" + this.mBufferId + " texture size: " + w + " " + h);
            GLES20.glBindFramebuffer(36160, 0);
            texture.dispose();
            return null;
        }
        this.mProgram.begin();
        this.mProgram.setUniform4fv("u_startColor", fArr, 0, 4);
        this.mProgram.setUniform4fv("u_endColor", fArr, 4, 4);
        this.mBackground.draw(this.mProgram);
        GLES20.glFlush();
        this.mProgram.end();
        int err = GLES20.glGetError();
        GLES20.glBindFramebuffer(36160, 0);
        if (err != 0) {
            Log.e("GenerateBackground", "render error: " + err);
            texture.dispose();
            return null;
        }
        return texture;
    }

    private void rebuildFrameBuffer() {
        int[] iArr = new int[1];
        if (this.mBufferId != 0) {
            GLES20.glDeleteFramebuffers(1, new int[]{this.mBufferId}, 0);
        }
        GLES20.glGenFramebuffers(1, iArr, 0);
        this.mBufferId = iArr[0];
    }

    /** 纯色兜底纹理：不依赖 FBO/着色器/ES3，任何设备可用，保证天空永不白屏 */
    private Texture solidColorTexture(float[] fArr) {
        int w = Math.max(1, this.mWidth);
        int h = Math.max(1, this.mHeight);
        Texture texture = new Texture(TextureData.Factory.createWithFormat(PixelFormat.RGBA_8888, w, h));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        int r = (int) (fArr[0] * 255.0f);
        int g = (int) (fArr[1] * 255.0f);
        int b = (int) (fArr[2] * 255.0f);
        int a = (int) (fArr[3] * 255.0f);
        java.nio.ByteBuffer data = java.nio.ByteBuffer.allocateDirect(w * h * 4).order(java.nio.ByteOrder.nativeOrder());
        for (int i = 0; i < w * h; i++) {
            data.put((byte) r);
            data.put((byte) g);
            data.put((byte) b);
            data.put((byte) a);
        }
        data.position(0);
        texture.bind();
        GLES20.glTexImage2D(3553, 0, 6408, w, h, 0, 6408, 5121, data);
        return texture;
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        this.mProgram.dispose();
        this.mBackground.dispose();
        int i = this.mBufferId;
        if (i != 0) {
            GLES20.glDeleteFramebuffers(1, new int[]{i}, 0);
            this.mBufferId = 0;
        }
    }
}
