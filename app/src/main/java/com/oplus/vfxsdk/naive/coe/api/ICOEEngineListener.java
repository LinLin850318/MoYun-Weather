package com.oplus.vfxsdk.naive.coe.api;

/* loaded from: classes.dex */
public interface ICOEEngineListener {

    /* loaded from: classes.dex */
    public static final class DefaultImpls {
        public static void onDestroyed(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onInit(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onLoaded(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onRenderQuit(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onRenderStart(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onStart(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onSurfaceChange(ICOEEngineListener iCOEEngineListener) {
        }

        public static void onUpdate(ICOEEngineListener iCOEEngineListener) {
        }
    }

    void onDestroyed();

    void onInit();

    void onLoaded();

    void onRenderQuit();

    void onRenderStart();

    void onStart();

    void onSurfaceChange();
}
