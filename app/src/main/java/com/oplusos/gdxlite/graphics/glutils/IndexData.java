package com.oplusos.gdxlite.graphics.glutils;

import com.oplusos.gdxlite.utils.Disposable;
import java.nio.ShortBuffer;

public interface IndexData extends Disposable {
    void bind();

    @Override // com.oplusos.gdxlite.utils.Disposable
    void dispose();

    ShortBuffer getBuffer();

    int getNumIndices();

    int getNumMaxIndices();

    void setIndices(short[] sArr, int i, int i2);

    void unbind();
}
