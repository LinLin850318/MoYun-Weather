package com.oplusos.gdxlite.graphics.glutils;

import android.opengl.GLES20;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.utils.BufferUtils;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class VertexBufferObjectSubData implements VertexData {
    public final VertexAttributes attributes;
    public final FloatBuffer buffer;
    public int bufferHandle;
    public final ByteBuffer byteBuffer;
    public final boolean isStatic;
    public final int usage;
    public boolean isDirty = false;
    public boolean isBound = false;

    public VertexBufferObjectSubData(boolean z, int i, VertexAttributes vertexAttributes) {
        this.isStatic = z;
        this.attributes = vertexAttributes;
        ByteBuffer newByteBuffer = BufferUtils.newByteBuffer(vertexAttributes.mVertexSize * i);
        this.byteBuffer = newByteBuffer;
        this.usage = z ? 35044 : 35048;
        FloatBuffer asFloatBuffer = newByteBuffer.asFloatBuffer();
        this.buffer = asFloatBuffer;
        this.bufferHandle = createBufferObject();
        asFloatBuffer.flip();
        newByteBuffer.flip();
    }

    private int createBufferObject() {
        int glGenBuffer = GLTool.glGenBuffer();
        GLES20.glBindBuffer(34962, glGenBuffer);
        GLES20.glBufferData(34962, this.byteBuffer.capacity(), null, this.usage);
        GLES20.glBindBuffer(34962, 0);
        return glGenBuffer;
    }

    private void bufferChanged() {
        if (this.isBound) {
            GLES20.glBufferSubData(34962, 0, this.byteBuffer.limit(), this.byteBuffer);
            this.isDirty = false;
        }
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void setVertices(float[] fArr, int i, int i2) {
        this.isDirty = true;
        this.buffer.limit(i2);
        this.buffer.put(fArr, i, i2);
        this.buffer.position(0);
        bufferChanged();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void bind(ShaderProgram shaderProgram) {
        bind(shaderProgram, null);
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void bind(ShaderProgram shaderProgram, int[] iArr) {
        GLES20.glBindBuffer(34962, this.bufferHandle);
        if (this.isDirty) {
            this.byteBuffer.limit(this.buffer.limit() * 4);
            GLES20.glBufferData(34962, this.byteBuffer.limit(), this.byteBuffer, this.usage);
            this.isDirty = false;
        }
        int size = this.attributes.size();
        if (iArr == null) {
            for (int i = 0; i < size; i++) {
                VertexAttribute vertexAttribute = this.attributes.get(i);
                int attributeLocation = shaderProgram.getAttributeLocation(vertexAttribute.mAlias);
                if (attributeLocation >= 0) {
                    shaderProgram.enableVertexAttribute(attributeLocation);
                    shaderProgram.setVertexAttribute(attributeLocation, vertexAttribute.mNumComponents, vertexAttribute.mType, vertexAttribute.mNormalized, this.attributes.mVertexSize, vertexAttribute.mOffset);
                }
            }
        } else {
            for (int i2 = 0; i2 < size; i2++) {
                VertexAttribute vertexAttribute2 = this.attributes.get(i2);
                int i3 = iArr[i2];
                if (i3 >= 0) {
                    shaderProgram.enableVertexAttribute(i3);
                    shaderProgram.setVertexAttribute(i3, vertexAttribute2.mNumComponents, vertexAttribute2.mType, vertexAttribute2.mNormalized, this.attributes.mVertexSize, vertexAttribute2.mOffset);
                }
            }
        }
        this.isBound = true;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void unbind(ShaderProgram shaderProgram) {
        unbind(shaderProgram, null);
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData
    public void unbind(ShaderProgram shaderProgram, int[] iArr) {
        int size = this.attributes.size();
        if (iArr == null) {
            for (int i = 0; i < size; i++) {
                shaderProgram.disableVertexAttribute(this.attributes.get(i).mAlias);
            }
        } else {
            for (int i2 = 0; i2 < size; i2++) {
                int i3 = iArr[i2];
                if (i3 >= 0) {
                    shaderProgram.disableVertexAttribute(i3);
                }
            }
        }
        GLES20.glBindBuffer(34962, 0);
        this.isBound = false;
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.VertexData, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        GLES20.glBindBuffer(34962, 0);
        GLTool.glDeleteBuffer(this.bufferHandle);
        this.bufferHandle = 0;
    }
}
