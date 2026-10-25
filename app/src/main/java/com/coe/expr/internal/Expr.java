package com.coe.expr.internal;

import kotlin.jvm.internal.DefaultConstructorMarker;

/* loaded from: classes.dex */
public abstract class Expr {
    public /* synthetic */ Expr(DefaultConstructorMarker defaultConstructorMarker) {
        this();
    }

    public abstract Object accept(ExprVisitor exprVisitor);

    public Expr() {
    }
}
