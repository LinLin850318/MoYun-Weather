package com.oplusos.gdxlite.utils;

public class GdxRuntimeException extends RuntimeException {
    private static final long serialVersionUID = 6735854402467673117L;

    public GdxRuntimeException(String str) {
        super(str);
    }

    public GdxRuntimeException(String str, Throwable th) {
        super(str, th);
    }
}
