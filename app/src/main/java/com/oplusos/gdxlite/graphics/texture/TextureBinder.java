package com.oplusos.gdxlite.graphics.texture;

public interface TextureBinder {
    void begin();

    int bind(GLTexture gLTexture);

    void end();
}
