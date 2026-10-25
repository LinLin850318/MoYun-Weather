package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class VariableExpr extends Expr {
    public final Token name;

    public VariableExpr(Token name) {
        super(null);
        Intrinsics.checkNotNullParameter(name, "name");
        this.name = name;
    }

    public final Token getName() {
        return this.name;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitVariableExpr(this);
    }
}
