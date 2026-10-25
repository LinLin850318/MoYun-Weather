package com.oplus.vfxsdk.common;

import com.coe.expr.Expressions;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

/* loaded from: classes.dex */
public final class COEExpressions {
    public final Expressions expressions = new Expressions();

    public COEExpressions(HashMap hashMap) {
        if (hashMap != null) {
            for (Object o : hashMap.entrySet()) {
                Map.Entry entry = (Map.Entry) o;
                this.expressions.define((String) entry.getKey(), (String) entry.getValue());
            }
        }
    }

    public final void define(String name, double d2) {
        Intrinsics.checkNotNullParameter(name, "name");
        this.expressions.define(name, d2);
    }

    public final void define(String name, String expression) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(expression, "expression");
        this.expressions.define(name, expression);
    }

    public final BigDecimal getValue(String expr, float f, float f2) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        if (expr.contains("origin")) {
            this.expressions.define("origin", f2);
        }
        return this.expressions.evalWithCache(expr);
    }
}
