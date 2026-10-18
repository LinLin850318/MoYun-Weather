package com.oplusos.gdxlite.graphics.glutils;

import android.opengl.GLES20;
import android.opengl.GLES30;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.utils.BufferUtils;
import com.oplusos.gdxlite.utils.IntArray;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class VertexBufferObjectWithVAO implements VertexData {
    public static final IntBuffer tmpHandle = BufferUtils.newIntBuffer(1);
    public final VertexAttributes attributes;
    public final FloatBuffer buffer;
    public int bufferHandle;
    public final ByteBuffer byteBuffer;
    public final boolean isStatic;
    public final int usage;
    public boolean isDirty = false;
    public boolean isBound = false;
    public int vaoHandle = -1;
    public IntArray cachedLocations = new IntArray();

    public VertexBufferObjectWithVAO(boolean z, int i, VertexAttributes vertexAttributes) {
        this.isStatic = z;
        this.attributes = vertexAttributes;
        ByteBuffer order = ByteBuffer.allocateDirect(vertexAttributes.mVertexSize * i).order(ByteOrder.nativeOrder());
        this.byteBuffer = order;
        FloatBuffer asFloatBuffer = order.asFloatBuffer();
        this.buffer = asFloatBuffer;
        asFloatBuffer.flip();
        order.flip();
        this.bufferHandle = GLTool.glGenBuffer();
        this.usage = z ? 35044 : 35048;
        createVAO();
    }

    private void bufferChanged() {
        if (this.isBound) {
            GLES20.glBufferData(34962, this.byteBuffer.limit(), this.byteBuffer, this.usage);
            this.isDirty = false;
        }
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void setVertices(float[] fArr, int i, int i2) {
        this.isDirty = true;
        this.buffer.put(fArr, i, i2);
        this.buffer.position(0);
        this.buffer.limit(i2);
        bufferChanged();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void bind(ShaderProgram shaderProgram) {
        bind(shaderProgram, null);
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void bind(ShaderProgram shaderProgram, int[] iArr) {
        GLES30.glBindVertexArray(this.vaoHandle);
        bindAttributes(shaderProgram, iArr);
        bindData();
        this.isBound = true;
    }

    public final void bindAttributes(ShaderProgram shaderProgram, int[] iArr) {
        ShaderProgram shaderProgram2;
        int i = 0;
        boolean z = this.cachedLocations.size != 0;
        int size = this.attributes.size();
        if (z) {
            if (iArr == null) {
                for (int i2 = 0; z && i2 < size; i2++) {
                    z = shaderProgram.getAttributeLocation(this.attributes.get(i2).mAlias) == this.cachedLocations.get(i2);
                }
            } else {
                z = iArr.length == this.cachedLocations.size;
                for (int i3 = 0; z && i3 < size; i3++) {
                    z = iArr[i3] == this.cachedLocations.get(i3);
                }
            }
        }
        if (z) {
            return;
        }
        GLES20.glBindBuffer(34962, this.bufferHandle);
        unbindAttributes(shaderProgram);
        this.cachedLocations.clear();
        while (i < size) {
            VertexAttribute vertexAttribute = this.attributes.get(i);
            if (iArr == null) {
                this.cachedLocations.add(shaderProgram.getAttributeLocation(vertexAttribute.mAlias));
            } else {
                this.cachedLocations.add(iArr[i]);
            }
            int i4 = this.cachedLocations.get(i);
            if (i4 < 0) {
                shaderProgram2 = shaderProgram;
            } else {
                shaderProgram.enableVertexAttribute(i4);
                shaderProgram2 = shaderProgram;
                shaderProgram2.setVertexAttribute(i4, vertexAttribute.mNumComponents, vertexAttribute.mType, vertexAttribute.mNormalized, this.attributes.mVertexSize, vertexAttribute.mOffset);
            }
            i++;
            shaderProgram = shaderProgram2;
        }
    }

    public final void unbindAttributes(ShaderProgram shaderProgram) {
        if (this.cachedLocations.size == 0) {
            return;
        }
        int size = this.attributes.size();
        for (int i = 0; i < size; i++) {
            int i2 = this.cachedLocations.get(i);
            if (i2 >= 0) {
                shaderProgram.disableVertexAttribute(i2);
            }
        }
    }

    public final void bindData() {
        if (this.isDirty) {
            GLES20.glBindBuffer(34962, this.bufferHandle);
            this.byteBuffer.limit(this.buffer.limit() * 4);
            GLES20.glBufferData(34962, this.byteBuffer.limit(), this.byteBuffer, this.usage);
            this.isDirty = false;
        }
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void unbind(ShaderProgram shaderProgram) {
        unbind(shaderProgram, null);
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void unbind(ShaderProgram shaderProgram, int[] iArr) {
        GLES30.glBindVertexArray(0);
        this.isBound = false;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        GLES20.glBindBuffer(34962, 0);
        GLTool.glDeleteBuffer(this.bufferHandle);
        this.bufferHandle = 0;
        deleteVAO();
    }

    public final void createVAO() {
        IntBuffer intBuffer = tmpHandle;
        intBuffer.clear();
        GLES30.glGenVertexArrays(1, intBuffer);
        this.vaoHandle = intBuffer.get();
    }

    public final void deleteVAO() {
        if (this.vaoHandle != -1) {
            IntBuffer intBuffer = tmpHandle;
            intBuffer.clear();
            intBuffer.put(this.vaoHandle);
            intBuffer.flip();
            GLES30.glDeleteVertexArrays(1, intBuffer);
            this.vaoHandle = -1;
        }
    }
}
