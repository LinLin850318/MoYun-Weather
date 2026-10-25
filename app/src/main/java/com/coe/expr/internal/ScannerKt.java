package com.coe.expr.internal;

import com.coe.expr.ExpressionException;

/* loaded from: classes.dex */
public abstract class ScannerKt {
    public static final void invalidToken(char c2) {
        throw new ExpressionException("Invalid token '" + c2 + '\'');
    }
}
