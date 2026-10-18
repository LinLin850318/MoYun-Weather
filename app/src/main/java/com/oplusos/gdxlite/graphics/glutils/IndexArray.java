package com.oplusos.gdxlite.graphics.glutils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class IndexArray implements IndexData {
    public final ShortBuffer buffer;
    public final ByteBuffer byteBuffer;
    public final boolean empty;

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void bind() {
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData, com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void unbind() {
    }

    public IndexArray(int i) {
        boolean z = i == 0;
        this.empty = z;
        ByteBuffer order = ByteBuffer.allocateDirect((z ? 1 : i) * 2).order(ByteOrder.nativeOrder());
        this.byteBuffer = order;
        ShortBuffer asShortBuffer = order.asShortBuffer();
        this.buffer = asShortBuffer;
        asShortBuffer.flip();
        order.flip();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public int getNumIndices() {
        if (this.empty) {
            return 0;
        }
        return this.buffer.limit();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public int getNumMaxIndices() {
        if (this.empty) {
            return 0;
        }
        return this.buffer.capacity();
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public void setIndices(short[] sArr, int i, int i2) {
        this.buffer.clear();
        this.buffer.put(sArr, i, i2);
        this.buffer.flip();
        this.byteBuffer.position(0);
        this.byteBuffer.limit(i2 << 1);
    }

    @Override // com.oplusos.gdxlite.graphics.glutils.IndexData
    public ShortBuffer getBuffer() {
        return this.buffer;
    }
}
