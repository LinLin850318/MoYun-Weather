package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes3.dex */
public final class LogicalExpr extends Expr {
    public final Expr left;
    public final Token operator;
    public final Expr right;

    public final Expr getLeft() {
        return this.left;
    }

    public final Token getOperator() {
        return this.operator;
    }

    public LogicalExpr(Expr left, Token operator, Expr right) {
        super(null);
        Intrinsics.checkNotNullParameter(left, "left");
        Intrinsics.checkNotNullParameter(operator, "operator");
        Intrinsics.checkNotNullParameter(right, "right");
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public final Expr getRight() {
        return this.right;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitLogicalExpr(this);
    }
}
