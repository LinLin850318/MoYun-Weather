package com.oplus.vfxsdk.naive.coe.api;

/* loaded from: classes.dex */
public interface ICOEEngine {
    int loadCOE2(String str, boolean z, boolean z2);

    /* loaded from: classes.dex */
    public static final class DefaultImpls {
        public static /* synthetic */ int loadCOE2$default(ICOEEngine iCOEEngine, String str, boolean z, boolean z2, int i, Object obj) {
            if (obj != null) {
                throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: loadCOE2");
            }
            if ((i & 2) != 0) {
                z = true;
            }
            if ((i & 4) != 0) {
                z2 = false;
            }
            return iCOEEngine.loadCOE2(str, z, z2);
        }
    }
}
