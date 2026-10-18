package com.oplusos.gdxlite.graphics.glutils;

import android.opengl.GLES20;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.utils.BufferUtils;
import com.oplusos.gdxlite.utils.GdxRuntimeException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class IndexBufferObjectSubData implements IndexData {
    public final ShortBuffer buffer;
    public int bufferHandle;
    public final ByteBuffer byteBuffer;
    public final boolean isDirect;
    public final int usage;
    public boolean isDirty = true;
    public boolean isBound = false;

    public IndexBufferObjectSubData(boolean z, int i) {
        ByteBuffer newByteBuffer = BufferUtils.newByteBuffer(i * 2);
        this.byteBuffer = newByteBuffer;
        this.isDirect = true;
        this.usage = z ? 35044 : 35048;
        ShortBuffer asShortBuffer = newByteBuffer.asShortBuffer();
        this.buffer = asShortBuffer;
        asShortBuffer.flip();
        newByteBuffer.flip();
        this.bufferHandle = createBufferObject();
    }

    public final int createBufferObject() {
        int glGenBuffer = GLTool.glGenBuffer();
        GLES20.glBindBuffer(34963, glGenBuffer);
        GLES20.glBufferData(34963, this.byteBuffer.capacity(), null, this.usage);
        GLES20.glBindBuffer(34963, 0);
        return glGenBuffer;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public int getNumIndices() {
        return this.buffer.limit();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public int getNumMaxIndices() {
        return this.buffer.capacity();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void setIndices(short[] sArr, int i, int i2) {
        this.isDirty = true;
        this.buffer.clear();
        this.buffer.put(sArr, i, i2);
        this.buffer.flip();
        this.byteBuffer.position(0);
        this.byteBuffer.limit(i2 << 1);
        if (this.isBound) {
            GLES20.glBufferSubData(34963, 0, this.byteBuffer.limit(), this.byteBuffer);
            this.isDirty = false;
        }
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public ShortBuffer getBuffer() {
        this.isDirty = true;
        return this.buffer;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void bind() {
        int i = this.bufferHandle;
        if (i == 0) {
            throw new GdxRuntimeException("IndexBufferObject cannot be used after it has been disposed.");
        }
        GLES20.glBindBuffer(34963, i);
        if (this.isDirty) {
            this.byteBuffer.limit(this.buffer.limit() * 2);
            GLES20.glBufferSubData(34963, 0, this.byteBuffer.limit(), this.byteBuffer);
            this.isDirty = false;
        }
        this.isBound = true;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void unbind() {
        GLES20.glBindBuffer(34963, 0);
        this.isBound = false;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        GLES20.glBindBuffer(34963, 0);
        GLTool.glDeleteBuffer(this.bufferHandle);
        this.bufferHandle = 0;
    }
}
