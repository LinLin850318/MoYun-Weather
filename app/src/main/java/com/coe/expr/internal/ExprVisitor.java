package com.coe.expr.internal;

/* loaded from: classes.dex */
public interface ExprVisitor {
    Object visitAssignExpr(AssignExpr assignExpr);

    Object visitBinaryExpr(BinaryExpr binaryExpr);

    Object visitCallExpr(CallExpr callExpr);

    Object visitGroupingExpr(GroupingExpr groupingExpr);

    Object visitLiteralExpr(LiteralExpr literalExpr);

    Object visitLogicalExpr(LogicalExpr logicalExpr);

    Object visitUnaryExpr(UnaryExpr unaryExpr);

    Object visitVariableExpr(VariableExpr variableExpr);
}
