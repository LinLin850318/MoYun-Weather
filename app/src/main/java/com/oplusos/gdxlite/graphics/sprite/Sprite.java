package com.oplusos.gdxlite.graphics.sprite;

import com.oplusos.gdxlite.Debugger;
import com.oplusos.gdxlite.math.MathUtils;
import com.oplusos.gdxlite.utils.Disposable;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class Sprite implements Disposable {
    public int mWidth = 1;
    public int mHeight = 1;

    public int getWidth() {
        return this.mWidth;
    }

    public int getHeight() {
        return this.mHeight;
    }

    public void resize(int i, int i2) {
        if (i < 1 || i > 5000) {
            Debugger.e("Sprite", "resize: width = " + i + ", out of range(1, 5000).");
        }
        if (i2 < 1 || i2 > 5000) {
            Debugger.e("Sprite", "resize: height = " + i2 + ", out of range(1, 5000).");
        }
        this.mWidth = MathUtils.clamp(i, 1, 5000);
        this.mHeight = MathUtils.clamp(i2, 1, 5000);
    }
}
