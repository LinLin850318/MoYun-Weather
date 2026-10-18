package com.oplusos.gdxlite;

import android.content.Context;
import com.oplusos.gdxlite.utils.FileUtil;
import com.oplusos.gdxlite.utils.GdxRuntimeException;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class GdxLite {
    public static void init(Context context) {
        if (context == null) {
            throw new GdxRuntimeException("Context cannot be null!");
        }
        FileUtil.init(context.getAssets());
        Debugger.registerLogSwitchObserver(context);
    }
}
