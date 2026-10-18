package com.oplusos.gdxlite.graphics.glutils;

import android.opengl.GLES20;
import com.oplusos.gdxlite.graphics.GLTool;
import com.oplusos.gdxlite.utils.GdxRuntimeException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class VertexBufferObject implements VertexData {
    public VertexAttributes attributes;
    public FloatBuffer buffer;
    public int bufferHandle;
    public ByteBuffer byteBuffer;
    public boolean isBound;
    public boolean isDirty;
    public boolean ownsBuffer;
    public int usage;

    public VertexBufferObject(boolean z, int i, VertexAttribute... vertexAttributeArr) {
        this(z, i, new VertexAttributes(vertexAttributeArr));
    }

    public VertexBufferObject(boolean z, int i, VertexAttributes vertexAttributes) {
        this.isDirty = false;
        this.isBound = false;
        this.bufferHandle = GLTool.glGenBuffer();
        ByteBuffer order = ByteBuffer.allocateDirect(vertexAttributes.mVertexSize * i).order(ByteOrder.nativeOrder());
        order.limit(0);
        setBuffer(order, true, vertexAttributes);
        setUsage(z ? 35044 : 35048);
    }

    public int getNumVertices() {
        return (this.buffer.limit() * 4) / this.attributes.mVertexSize;
    }

    public void setBuffer(Buffer buffer, boolean z, VertexAttributes vertexAttributes) {
        if (this.isBound) {
            throw new GdxRuntimeException("Cannot change attributes while VBO is bound");
        }
        this.attributes = vertexAttributes;
        if (buffer instanceof ByteBuffer) {
            ByteBuffer byteBuffer = (ByteBuffer) buffer;
            this.byteBuffer = byteBuffer;
            this.ownsBuffer = z;
            int limit = byteBuffer.limit();
            ByteBuffer byteBuffer2 = this.byteBuffer;
            byteBuffer2.limit(byteBuffer2.capacity());
            this.buffer = this.byteBuffer.asFloatBuffer();
            this.byteBuffer.limit(limit);
            this.buffer.limit(limit / 4);
            return;
        }
        throw new GdxRuntimeException("Only ByteBuffer is currently supported");
    }

    public final void bufferChanged() {
        if (this.isBound) {
            GLES20.glBufferData(34962, this.byteBuffer.limit(), this.byteBuffer, this.usage);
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

    public void updateVertices(int i, float[] fArr, int i2, int i3) {
        this.isDirty = true;
        int position = this.buffer.position();
        this.buffer.position(i);
        this.buffer.put(fArr, i2, i3);
        this.buffer.position(position);
        bufferChanged();
    }

    public void setUsage(int i) {
        if (this.isBound) {
            throw new GdxRuntimeException("Cannot change usage while VBO is bound");
        }
        this.usage = i;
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
