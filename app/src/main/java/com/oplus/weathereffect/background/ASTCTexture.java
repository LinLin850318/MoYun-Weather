package com.oplus.weathereffect.background;

import android.opengl.GLES20;
import android.os.Trace;
import android.util.Log;
import com.oplus.weathereffect.Debugger;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureData;
import com.oplusos.gdxlite.utils.FileUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ASTCTexture extends Texture {
    public final String TAG;
    public int mDepth;
    public String mFileName;
    public final int mFormat;
    public int mHeight;
    public int mWidth;

    /** 墨云 v1.9.68：ASTC 能力缓存（GL 线程内惰性检测）。
     *  OPPO 原版在任何设备上都假设 ASTC 可用，驱动不支持时 glCompressedTexImage2D
     *  静默失败（GL 错误不抛异常），纹理内容为空 → 背景渲染整片白。 */
    private static Boolean sAstcSupported = null;

    private static boolean isAstcSupported() {
        if (sAstcSupported == null) {
            try {
                String extensions = GLES20.glGetString(2913 /* GL_EXTENSIONS */);
                sAstcSupported = extensions != null &&
                    (extensions.contains("GL_KHR_texture_compression_astc_ldr")
                        || extensions.contains("GL_KHR_texture_compression_astc")
                        || extensions.contains("GL_OES_texture_compression_astc")
                        || extensions.contains("ASTC"));
                Debugger.d("ASTCTexture", "ASTC supported on this device: " + sAstcSupported);
            } catch (Throwable t) {
                sAstcSupported = false;
            }
        }
        return sAstcSupported.booleanValue();
    }

    /** 按文件名取降级天空色（RGBA），与 OPPO 原版 bg 时段色一致 */
    private static int[] fallbackColorFor(String fileName) {
        String f = fileName == null ? "" : fileName;
        if (f.contains("morning")) return new int[]{137, 164, 234, 255};      // 晨间天蓝
        if (f.contains("nightfall")) return new int[]{250, 184, 133, 255};    // 傍晚暮橙
        if (f.contains("sun_nightfall")) return new int[]{250, 184, 133, 255};
        if (f.contains("noon")) return new int[]{129, 178, 222, 255};         // 正午
        return new int[]{115, 166, 235, 255};                                 // 默认天空蓝
    }

    @Override // com.oplusos.gdxlite.graphics.texture.Texture
    public void load(TextureData textureData) {
    }

    public ASTCTexture(String str) {
        super(3553, GLTool.glGenTexture(), (TextureData) null);
        this.TAG = ASTCTexture.class.getSimpleName();
        this.mFormat = 37808;
        this.mFileName = str;
        load();
    }

    @Override // com.oplusos.gdxlite.graphics.texture.Texture
    public int getWidth() {
        return this.mWidth;
    }

    @Override // com.oplusos.gdxlite.graphics.texture.Texture
    public int getHeight() {
        return this.mHeight;
    }

    /** 上传纯色降级纹理（RGBA），保证背景永不白屏 */
    private void uploadFallbackColor(int w, int h) {
        int cw = Math.max(1, w);
        int ch = Math.max(1, h);
        int[] rgb = fallbackColorFor(this.mFileName);
        ByteBuffer data = ByteBuffer.allocateDirect(cw * ch * 4).order(ByteOrder.nativeOrder());
        for (int idx = 0; idx < cw * ch; idx++) {
            data.put((byte) rgb[0]);
            data.put((byte) rgb[1]);
            data.put((byte) rgb[2]);
            data.put((byte) rgb[3]);
        }
        data.position(0);
        GLES20.glTexImage2D(3553, 0, 6408 /* GL_RGBA */, cw, ch, 0, 6408, 5121 /* GL_UNSIGNED_BYTE */, data);
        GLES20.glTexParameteri(3553, 10242, 10497);
        GLES20.glTexParameteri(3553, 10243, 10497);
        GLES20.glTexParameteri(3553, 10241, 9729);
        GLES20.glTexParameteri(3553, 10240, 9729);
        Debugger.w(this.TAG, "ASTC unavailable, fallback to solid sky color: " + this.mFileName);
    }

    public void load() {
        Log.d(this.TAG, "Load ASTC Texture, " + this.mFileName);
        bind();
        Trace.beginSection("read texture");
        int w = 1;
        int h = 1;
        boolean ok = false;
        if (!isAstcSupported()) {
            uploadFallbackColor(w, h);
            Trace.endSection();
            return;
        }
        try {
            InputStream internal = FileUtil.internal(this.mFileName);
            byte[] bArr = new byte[16];
            internal.read(bArr);
            ByteBuffer wrap = ByteBuffer.wrap(bArr);
            wrap.order(ByteOrder.LITTLE_ENDIAN);
            wrap.position(4);
            wrap.get();
            wrap.get();
            wrap.get();
            int i = wrap.getShort() & 65535;
            wrap.get();
            int i2 = wrap.getShort() & 65535;
            int i3 = wrap.getShort() & 65535;
            this.mWidth = i;
            this.mHeight = i2;
            this.mDepth = i3;
            w = i;
            h = i2;
            int available = internal.available();
            byte[] bArr2 = new byte[available];
            internal.read(bArr2);
            internal.close();
            ByteBuffer allocateDirect = ByteBuffer.allocateDirect(available);
            allocateDirect.put(bArr2).position(0);
            GLES20.glCompressedTexImage2D(3553, 0, 37808, i, i2, 0, available, allocateDirect);
            GLES20.glTexParameteri(3553, 10242, 10497);
            GLES20.glTexParameteri(3553, 10243, 10497);
            GLES20.glTexParameteri(3553, 10241, 9729);
            GLES20.glTexParameteri(3553, 10240, 9729);
            if (GLES20.glGetError() != 0) {
                Debugger.d(this.TAG, "Load ASTC texture failed!");
                // 驱动拒收 ASTC（格式/扩展缺失）→ 用解析到的尺寸降级纯色，避免白屏
                uploadFallbackColor(w, h);
            } else {
                ok = true;
            }
        } catch (IOException e) {
            e.printStackTrace();
            // 资源缺失 → 降级纯色
            uploadFallbackColor(w, h);
        } catch (Throwable t) {
            Debugger.e(this.TAG, "ASTC load fatal: " + t);
            uploadFallbackColor(w, h);
        } finally {
            Trace.endSection();
        }
        if (!ok) {
            Debugger.w(this.TAG, "background astc degraded: " + this.mFileName);
        }
    }

    @Override // com.oplusos.gdxlite.graphics.texture.Texture, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        delete();
    }
}
