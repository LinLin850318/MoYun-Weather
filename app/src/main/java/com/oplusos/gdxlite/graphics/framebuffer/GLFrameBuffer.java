package com.oplusos.gdxlite.graphics.framebuffer;

import android.opengl.GLES20;
import android.opengl.GLES30;
import com.oplusos.gdxlite.Debugger;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.texture.GLTexture;
import com.oplusos.gdxlite.math.MathUtils;
import com.oplusos.gdxlite.utils.Array;
import com.oplusos.gdxlite.utils.Disposable;
import java.util.Iterator;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class GLFrameBuffer implements Disposable {
    public static boolean defaultFramebufferHandleInitialized = false;
    public static int mDefaultFBOHandle;
    public GLFrameBufferBuilder mBufferBuilder;
    public int mDepthBufferHandle;
    public int mDepthStencilPackedBufferHandle;
    public int mFBOHandle;
    public boolean mHasDepthStencilPackedBuffer;
    public boolean mIsMRT;
    public int mStencilBufferHandle;
    public Array mTextureAttachments = new Array();

    public abstract void attachFrameBufferColorTexture(GLTexture gLTexture);

    public abstract GLTexture createTexture(FrameBufferTextureAttachmentSpec frameBufferTextureAttachmentSpec);

    public abstract void disposeColorTexture(GLTexture gLTexture);

    public GLTexture getColorBufferTexture() {
        return (GLTexture) this.mTextureAttachments.first();
    }

    public void build() {
        int i;
        if (!defaultFramebufferHandleInitialized) {
            defaultFramebufferHandleInitialized = true;
            mDefaultFBOHandle = 0;
        }
        int glGenFramebuffer = GLTool.glGenFramebuffer();
        this.mFBOHandle = glGenFramebuffer;
        GLES20.glBindFramebuffer(36160, glGenFramebuffer);
        GLFrameBufferBuilder gLFrameBufferBuilder = this.mBufferBuilder;
        int i2 = gLFrameBufferBuilder.width;
        int i3 = gLFrameBufferBuilder.height;
        if (gLFrameBufferBuilder.hasDepthRenderBuffer) {
            int glGenRenderbuffer = GLTool.glGenRenderbuffer();
            this.mDepthBufferHandle = glGenRenderbuffer;
            GLES20.glBindRenderbuffer(36161, glGenRenderbuffer);
            GLES20.glRenderbufferStorage(36161, this.mBufferBuilder.depthRenderBufferSpec.internalFormat, i2, i3);
        }
        if (this.mBufferBuilder.hasStencilRenderBuffer) {
            int glGenRenderbuffer2 = GLTool.glGenRenderbuffer();
            this.mStencilBufferHandle = glGenRenderbuffer2;
            GLES20.glBindRenderbuffer(36161, glGenRenderbuffer2);
            GLES20.glRenderbufferStorage(36161, this.mBufferBuilder.stencilRenderBufferSpec.internalFormat, i2, i3);
        }
        if (this.mBufferBuilder.hasPackedStencilDepthRenderBuffer) {
            int glGenRenderbuffer3 = GLTool.glGenRenderbuffer();
            this.mDepthStencilPackedBufferHandle = glGenRenderbuffer3;
            GLES20.glBindRenderbuffer(36161, glGenRenderbuffer3);
            GLES20.glRenderbufferStorage(36161, this.mBufferBuilder.packedStencilDepthRenderBufferSpec.internalFormat, i2, i3);
        }
        Array array = this.mBufferBuilder.textureAttachmentSpecs;
        boolean z = array.size > 1;
        this.mIsMRT = z;
        if (z) {
            Iterator it = array.iterator();
            i = 0;
            while (it.hasNext()) {
                FrameBufferTextureAttachmentSpec frameBufferTextureAttachmentSpec = (FrameBufferTextureAttachmentSpec) it.next();
                GLTexture createTexture = createTexture(frameBufferTextureAttachmentSpec);
                this.mTextureAttachments.add(createTexture);
                if (frameBufferTextureAttachmentSpec.isColorTexture()) {
                    GLES20.glFramebufferTexture2D(36160, i + 36064, 3553, createTexture.getHandle(), 0);
                    i++;
                } else if (frameBufferTextureAttachmentSpec.isDepth) {
                    GLES20.glFramebufferTexture2D(36160, 36096, 3553, createTexture.getHandle(), 0);
                } else if (frameBufferTextureAttachmentSpec.isStencil) {
                    GLES20.glFramebufferTexture2D(36160, 36128, 3553, createTexture.getHandle(), 0);
                }
            }
        } else {
            GLTexture createTexture2 = createTexture((FrameBufferTextureAttachmentSpec) array.first());
            this.mTextureAttachments.add(createTexture2);
            GLES20.glBindTexture(createTexture2.mTarget, createTexture2.getHandle());
            i = 0;
        }
        if (this.mIsMRT) {
            int[] iArr = new int[i];
            for (int i4 = 0; i4 < i; i4++) {
                iArr[i4] = i4 + 36064;
            }
            GLES30.glDrawBuffers(i, iArr, 0);
        } else {
            attachFrameBufferColorTexture((GLTexture) this.mTextureAttachments.first());
        }
        if (this.mBufferBuilder.hasDepthRenderBuffer) {
            GLES20.glFramebufferRenderbuffer(36160, 36096, 36161, this.mDepthBufferHandle);
        }
        if (this.mBufferBuilder.hasStencilRenderBuffer) {
            GLES20.glFramebufferRenderbuffer(36160, 36128, 36161, this.mStencilBufferHandle);
        }
        if (this.mBufferBuilder.hasPackedStencilDepthRenderBuffer) {
            GLES20.glFramebufferRenderbuffer(36160, 33306, 36161, this.mDepthStencilPackedBufferHandle);
        }
        GLES20.glBindRenderbuffer(36161, 0);
        Iterator it2 = this.mTextureAttachments.iterator();
        while (it2.hasNext()) {
            GLES20.glBindTexture(((GLTexture) it2.next()).mTarget, 0);
        }
        int glCheckFramebufferStatus = GLES20.glCheckFramebufferStatus(36160);
        GLES20.glBindFramebuffer(36160, mDefaultFBOHandle);
        if (glCheckFramebufferStatus != 36053) {
            Iterator it3 = this.mTextureAttachments.iterator();
            while (it3.hasNext()) {
                disposeColorTexture((GLTexture) it3.next());
            }
            if (this.mHasDepthStencilPackedBuffer) {
                GLTool.glDeleteBuffer(this.mDepthStencilPackedBufferHandle);
            } else {
                if (this.mBufferBuilder.hasDepthRenderBuffer) {
                    GLTool.glDeleteRenderbuffer(this.mDepthBufferHandle);
                }
                if (this.mBufferBuilder.hasStencilRenderBuffer) {
                    GLTool.glDeleteRenderbuffer(this.mStencilBufferHandle);
                }
            }
            GLTool.glDeleteFramebuffer(this.mFBOHandle);
            if (glCheckFramebufferStatus == 36054) {
                throw new IllegalStateException("Frame buffer couldn't be constructed: incomplete attachment");
            }
            if (glCheckFramebufferStatus == 36057) {
                throw new IllegalStateException("Frame buffer couldn't be constructed: incomplete dimensions");
            }
            if (glCheckFramebufferStatus == 36055) {
                throw new IllegalStateException("Frame buffer couldn't be constructed: missing attachment");
            }
            if (glCheckFramebufferStatus == 36061) {
                throw new IllegalStateException("Frame buffer couldn't be constructed: unsupported combination of formats");
            }
            throw new IllegalStateException("Frame buffer couldn't be constructed: unknown error " + glCheckFramebufferStatus);
        }
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Iterator it = this.mTextureAttachments.iterator();
        while (it.hasNext()) {
            disposeColorTexture((GLTexture) it.next());
        }
        if (this.mHasDepthStencilPackedBuffer) {
            GLTool.glDeleteRenderbuffer(this.mDepthStencilPackedBufferHandle);
        } else {
            if (this.mBufferBuilder.hasDepthRenderBuffer) {
                GLTool.glDeleteRenderbuffer(this.mDepthBufferHandle);
            }
            if (this.mBufferBuilder.hasStencilRenderBuffer) {
                GLTool.glDeleteRenderbuffer(this.mStencilBufferHandle);
            }
        }
        GLTool.glDeleteFramebuffer(this.mFBOHandle);
    }

    public void bind() {
        GLES20.glBindFramebuffer(36160, this.mFBOHandle);
    }

    public static void unbind() {
        GLES20.glBindFramebuffer(36160, mDefaultFBOHandle);
    }

    public void begin() {
        bind();
        setFrameBufferViewport();
    }

    public final void setFrameBufferViewport() {
        GLFrameBufferBuilder gLFrameBufferBuilder = this.mBufferBuilder;
        GLES20.glViewport(0, 0, gLFrameBufferBuilder.width, gLFrameBufferBuilder.height);
    }

    public void end(int i, int i2, int i3, int i4) {
        unbind();
        GLES20.glViewport(i, i2, i3, i4);
    }

    public int getHeight() {
        return this.mBufferBuilder.height;
    }

    public int getWidth() {
        return this.mBufferBuilder.width;
    }

    public static class FrameBufferTextureAttachmentSpec {
        public PixelFormat format;
        public boolean isDepth;
        public boolean isStencil;

        public FrameBufferTextureAttachmentSpec(PixelFormat pixelFormat) {
            this.format = pixelFormat;
        }

        public boolean isColorTexture() {
            return (this.isDepth || this.isStencil) ? false : true;
        }
    }

    public static class FrameBufferRenderBufferAttachmentSpec {
        public int internalFormat;

        public FrameBufferRenderBufferAttachmentSpec(int i) {
            this.internalFormat = i;
        }
    }

    public static abstract class GLFrameBufferBuilder {
        public FrameBufferRenderBufferAttachmentSpec depthRenderBufferSpec;
        public boolean hasDepthRenderBuffer;
        public boolean hasPackedStencilDepthRenderBuffer;
        public boolean hasStencilRenderBuffer;
        public int height;
        public FrameBufferRenderBufferAttachmentSpec packedStencilDepthRenderBufferSpec;
        public FrameBufferRenderBufferAttachmentSpec stencilRenderBufferSpec;
        public Array textureAttachmentSpecs = new Array();
        public int width;

        public GLFrameBufferBuilder(int i, int i2) {
            if (i < 1 || i > 5000) {
                Debugger.e("GLFrameBufferBuilder", "Width is out of range: " + i);
            }
            if (i2 < 1 || i2 > 5000) {
                Debugger.e("GLFrameBufferBuilder", "Height is out of range: " + i2);
            }
            this.width = MathUtils.clamp(i, 1, 5000);
            this.height = MathUtils.clamp(i2, 1, 5000);
        }

        public GLFrameBufferBuilder addColorTextureAttachment(PixelFormat pixelFormat) {
            this.textureAttachmentSpecs.add(new FrameBufferTextureAttachmentSpec(pixelFormat));
            return this;
        }

        public GLFrameBufferBuilder addBasicColorTextureAttachment(PixelFormat pixelFormat) {
            return addColorTextureAttachment(pixelFormat);
        }

        public GLFrameBufferBuilder addDepthRenderBuffer(int i) {
            this.depthRenderBufferSpec = new FrameBufferRenderBufferAttachmentSpec(i);
            this.hasDepthRenderBuffer = true;
            return this;
        }

        public GLFrameBufferBuilder addStencilRenderBuffer(int i) {
            this.stencilRenderBufferSpec = new FrameBufferRenderBufferAttachmentSpec(i);
            this.hasStencilRenderBuffer = true;
            return this;
        }

        public GLFrameBufferBuilder addBasicDepthRenderBuffer() {
            return addDepthRenderBuffer(33189);
        }

        public GLFrameBufferBuilder addBasicStencilRenderBuffer() {
            return addStencilRenderBuffer(36168);
        }
    }

    public static class FrameBufferBuilder extends GLFrameBufferBuilder {
        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addBasicColorTextureAttachment(PixelFormat pixelFormat) {
            return super.addBasicColorTextureAttachment(pixelFormat);
        }

        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addBasicDepthRenderBuffer() {
            return super.addBasicDepthRenderBuffer();
        }

        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addBasicStencilRenderBuffer() {
            return super.addBasicStencilRenderBuffer();
        }

        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addColorTextureAttachment(PixelFormat pixelFormat) {
            return super.addColorTextureAttachment(pixelFormat);
        }

        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addDepthRenderBuffer(int i) {
            return super.addDepthRenderBuffer(i);
        }

        @Override // com.oplusos.gdxlite.graphics.framebuffer.GLFrameBuffer.GLFrameBufferBuilder
        public /* bridge */ /* synthetic */ GLFrameBufferBuilder addStencilRenderBuffer(int i) {
            return super.addStencilRenderBuffer(i);
        }

        public FrameBufferBuilder(int i, int i2) {
            super(i, i2);
        }
    }
}
