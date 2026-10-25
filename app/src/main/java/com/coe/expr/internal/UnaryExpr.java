package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class UnaryExpr extends Expr {
    public final Token operator;
    public final Expr right;

    public final Token getOperator() {
        return this.operator;
    }

    public UnaryExpr(Token operator, Expr right) {
        super(null);
        Intrinsics.checkNotNullParameter(operator, "operator");
        Intrinsics.checkNotNullParameter(right, "right");
        this.operator = operator;
        this.right = right;
    }

    public final Expr getRight() {
        return this.right;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitUnaryExpr(this);
    }
}
