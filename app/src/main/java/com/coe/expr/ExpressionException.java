package com.coe.expr;

import com.oplus.pantanal.seedling.constants.Constants;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final class ExpressionException extends RuntimeException {
    public ExpressionException(String message) {
        super(message);
        Intrinsics.checkNotNullParameter(message, "message");
    }
}
