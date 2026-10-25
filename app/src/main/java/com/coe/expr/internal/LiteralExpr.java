package com.coe.expr.internal;

import java.math.BigDecimal;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class LiteralExpr extends Expr {
    public final BigDecimal value;

    public LiteralExpr(BigDecimal value) {
        super(null);
        Intrinsics.checkNotNullParameter(value, "value");
        this.value = value;
    }

    public final BigDecimal getValue() {
        return this.value;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitLiteralExpr(this);
    }
}
