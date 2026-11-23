package com.oplusos.gdxlite.utils;

public abstract class Dispose {
    public static void dispose(Disposable disposable) {
        if (disposable != null) {
            disposable.dispose();
        }
    }
}
