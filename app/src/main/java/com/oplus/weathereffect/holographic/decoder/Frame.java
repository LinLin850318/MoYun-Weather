package com.oplus.weathereffect.holographic.decoder;

import java.nio.ByteBuffer;

public class Frame {
    public ByteBuffer byteBuffer;
    public int height;
    public boolean isFlipX;
    public boolean isFlipY;
    public int position;
    public int rotation;
    public long timestamp;
    public int width;

    public Frame(ByteBuffer byteBuffer, int i, int i2, int i3, long j, int i4, boolean z, boolean z2) {
        this.byteBuffer = byteBuffer;
        this.width = i;
        this.height = i2;
        this.position = i3;
        this.timestamp = j;
        this.rotation = i4;
        this.isFlipX = z;
        this.isFlipY = z2;
    }

    public ByteBuffer getByteBuffer() {
        return this.byteBuffer;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }
}
