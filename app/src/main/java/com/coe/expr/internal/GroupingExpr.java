package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class GroupingExpr extends Expr {
    public final Expr expression;

    public GroupingExpr(Expr expression) {
        super(null);
        Intrinsics.checkNotNullParameter(expression, "expression");
        this.expression = expression;
    }

    public final Expr getExpression() {
        return this.expression;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitGroupingExpr(this);
    }
}
