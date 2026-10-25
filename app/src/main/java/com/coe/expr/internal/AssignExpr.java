package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes3.dex */
public final class AssignExpr extends Expr {
    public final Token name;
    public final Expr value;

    public final Token getName() {
        return this.name;
    }

    public AssignExpr(Token name, Expr value) {
        super(null);
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(value, "value");
        this.name = name;
        this.value = value;
    }

    public final Expr getValue() {
        return this.value;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitAssignExpr(this);
    }
}
