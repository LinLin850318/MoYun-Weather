package com.oplusos.gdxlite;

import android.content.Context;
import com.oplusos.gdxlite.utils.FileUtil;
import com.oplusos.gdxlite.utils.GdxRuntimeException;

public abstract class GdxLite {
    public static void init(Context context) {
        if (context == null) {
            throw new GdxRuntimeException("Context cannot be null!");
        }
        FileUtil.init(context.getAssets());
        Debugger.registerLogSwitchObserver(context);
    }
}
