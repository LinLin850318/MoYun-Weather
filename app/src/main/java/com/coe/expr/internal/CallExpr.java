package com.coe.expr.internal;

import java.util.List;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes3.dex */
public final class CallExpr extends Expr {
    public final List arguments;
    public final String name;

    public final String getName() {
        return this.name;
    }

    public CallExpr(String name, List arguments) {
        super(null);
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(arguments, "arguments");
        this.name = name;
        this.arguments = arguments;
    }

    public final List getArguments() {
        return this.arguments;
    }

    @Override // com.coe.expr.internal.Expr
    public Object accept(ExprVisitor visitor) {
        Intrinsics.checkNotNullParameter(visitor, "visitor");
        return visitor.visitCallExpr(this);
    }
}
