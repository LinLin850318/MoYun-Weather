package com.coe.expr.internal;

import android.util.Log;
import com.coe.expr.ExpressionException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class Evaluator implements ExprVisitor {
    public final Map functions;
    public MathContext mathContext;
    public final LinkedHashMap variables;

    /* loaded from: classes.dex */
    public /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;

        static {
            int[] iArr = new int[TokenType.values().length];
            try {
                iArr[TokenType.BAR_BAR.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                iArr[TokenType.AMP_AMP.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                iArr[TokenType.PLUS.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                iArr[TokenType.MINUS.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                iArr[TokenType.STAR.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                iArr[TokenType.SLASH.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                iArr[TokenType.MODULO.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                iArr[TokenType.EXPONENT.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                iArr[TokenType.EQUAL_EQUAL.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            try {
                iArr[TokenType.NOT_EQUAL.ordinal()] = 10;
            } catch (NoSuchFieldError unused10) {
            }
            try {
                iArr[TokenType.GREATER.ordinal()] = 11;
            } catch (NoSuchFieldError unused11) {
            }
            try {
                iArr[TokenType.GREATER_EQUAL.ordinal()] = 12;
            } catch (NoSuchFieldError unused12) {
            }
            try {
                iArr[TokenType.LESS.ordinal()] = 13;
            } catch (NoSuchFieldError unused13) {
            }
            try {
                iArr[TokenType.LESS_EQUAL.ordinal()] = 14;
            } catch (NoSuchFieldError unused14) {
            }
            try {
                iArr[TokenType.SQUARE_ROOT.ordinal()] = 15;
            } catch (NoSuchFieldError unused15) {
            }
            $EnumSwitchMapping$0 = iArr;
        }
    }

    public Evaluator() {
        MathContext DECIMAL64 = MathContext.DECIMAL64;
        Intrinsics.checkNotNullExpressionValue(DECIMAL64, "DECIMAL64");
        this.mathContext = DECIMAL64;
        this.variables = new LinkedHashMap();
        this.functions = new LinkedHashMap();
    }

    public final MathContext getMathContext$coeexpr_1_1_0_release() {
        return this.mathContext;
    }

    public final void define(String str, BigDecimal bigDecimal) {
        LinkedHashMap linkedHashMap = this.variables;
        Pair pair = TuplesKt.to(str, bigDecimal);
        linkedHashMap.put(pair.getFirst(), pair.getSecond());
    }

    public final Evaluator define(String name, Expr expr) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(expr, "expr");
        String lowerCase = name.toLowerCase();
        Intrinsics.checkNotNullExpressionValue(lowerCase, "this as java.lang.String).toLowerCase()");
        define(lowerCase, eval(expr));
        return this;
    }

    public final Evaluator addFunction(String name, Function function) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(function, "function");
        Map map = this.functions;
        String lowerCase = name.toLowerCase();
        Intrinsics.checkNotNullExpressionValue(lowerCase, "this as java.lang.String).toLowerCase()");
        Pair pair = TuplesKt.to(lowerCase, function);
        map.put(pair.getFirst(), pair.getSecond());
        return this;
    }

    public final BigDecimal eval(Expr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        return (BigDecimal) expr.accept(this);
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitAssignExpr(AssignExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        BigDecimal eval = eval(expr.getValue());
        define(expr.getName().getLexeme(), eval);
        return eval;
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitLogicalExpr(LogicalExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        Expr left = expr.getLeft();
        Expr right = expr.getRight();
        int i = WhenMappings.$EnumSwitchMapping$0[expr.getOperator().getType().ordinal()];
        if (i == 1) {
            return or(left, right);
        }
        if (i == 2) {
            return and(left, right);
        }
        throw new ExpressionException("Invalid logical operator '" + expr.getOperator().getLexeme() + '\'');
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitBinaryExpr(BinaryExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        BigDecimal eval = eval(expr.getLeft());
        BigDecimal eval2 = eval(expr.getRight());
        switch (WhenMappings.$EnumSwitchMapping$0[expr.getOperator().getType().ordinal()]) {
            case 3:
                BigDecimal add = eval.add(eval2);
                Intrinsics.checkNotNullExpressionValue(add, "this.add(other)");
                return add;
            case 4:
                BigDecimal subtract = eval.subtract(eval2);
                Intrinsics.checkNotNullExpressionValue(subtract, "this.subtract(other)");
                return subtract;
            case 5:
                BigDecimal multiply = eval.multiply(eval2);
                Intrinsics.checkNotNullExpressionValue(multiply, "this.multiply(other)");
                return multiply;
            case 6:
                BigDecimal divide = eval.divide(eval2, this.mathContext);
                Intrinsics.checkNotNullExpressionValue(divide, "divide(...)");
                return divide;
            case 7:
                BigDecimal remainder = eval.remainder(eval2, this.mathContext);
                Intrinsics.checkNotNullExpressionValue(remainder, "remainder(...)");
                return remainder;
            case 8:
                return pow(eval, eval2);
            case 9:
                return toBigDecimal(Intrinsics.areEqual(eval, eval2));
            case 10:
                return toBigDecimal(!Intrinsics.areEqual(eval, eval2));
            case 11:
                return toBigDecimal(eval.compareTo(eval2) > 0);
            case 12:
                return toBigDecimal(eval.compareTo(eval2) >= 0);
            case 13:
                return toBigDecimal(eval.compareTo(eval2) < 0);
            case 14:
                return toBigDecimal(eval.compareTo(eval2) <= 0);
            default:
                throw new ExpressionException("Invalid binary operator '" + expr.getOperator().getLexeme() + '\'');
        }
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitUnaryExpr(UnaryExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        BigDecimal eval = eval(expr.getRight());
        int i = WhenMappings.$EnumSwitchMapping$0[expr.getOperator().getType().ordinal()];
        if (i != 4) {
            if (i == 15) {
                return pow(eval, new BigDecimal(0.5d));
            }
            throw new ExpressionException("Invalid unary operator");
        }
        BigDecimal negate = eval.negate();
        Intrinsics.checkNotNull(negate);
        return negate;
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitCallExpr(CallExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        String name = expr.getName();
        Map map = this.functions;
        String lowerCase = name.toLowerCase();
        Intrinsics.checkNotNullExpressionValue(lowerCase, "this as java.lang.String).toLowerCase()");
        Function function = (Function) map.get(lowerCase);
        if (function == null) {
            throw new ExpressionException("Undefined function '" + name + '\'');
        }
        List arguments = expr.getArguments();
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(arguments, 10));
        Iterator it = arguments.iterator();
        while (it.hasNext()) {
            arrayList.add(eval((Expr) it.next()));
        }
        return function.call(arrayList);
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitLiteralExpr(LiteralExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        return expr.getValue();
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitVariableExpr(VariableExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        String lexeme = expr.getName().getLexeme();
        try {
            LinkedHashMap linkedHashMap = this.variables;
            String lowerCase = lexeme.toLowerCase();
            Intrinsics.checkNotNullExpressionValue(lowerCase, "this as java.lang.String).toLowerCase()");
            BigDecimal bigDecimal = (BigDecimal) linkedHashMap.get(lowerCase);
            if (bigDecimal != null) {
                return bigDecimal;
            }
            throw new ExpressionException("Undefined variable '" + lexeme + '\'');
        } catch (ExpressionException e) {
            Log.e("VFX:Expression", "Error accessing variable '" + lexeme + "': " + e.getMessage());
            BigDecimal bigDecimal2 = BigDecimal.ZERO;
            Intrinsics.checkNotNull(bigDecimal2);
            return bigDecimal2;
        }
    }

    @Override // com.coe.expr.internal.ExprVisitor
    public BigDecimal visitGroupingExpr(GroupingExpr expr) {
        Intrinsics.checkNotNullParameter(expr, "expr");
        return eval(expr.getExpression());
    }

    public final BigDecimal or(Expr expr, Expr expr2) {
        if (!isTruthy(eval(expr))) {
            return toBigDecimal(isTruthy(eval(expr2)));
        }
        BigDecimal ONE = BigDecimal.ONE;
        Intrinsics.checkNotNullExpressionValue(ONE, "ONE");
        return ONE;
    }

    public final BigDecimal and(Expr expr, Expr expr2) {
        if (isTruthy(eval(expr))) {
            return toBigDecimal(isTruthy(eval(expr2)));
        }
        BigDecimal ZERO = BigDecimal.ZERO;
        Intrinsics.checkNotNullExpressionValue(ZERO, "ZERO");
        return ZERO;
    }

    public final boolean isTruthy(BigDecimal bigDecimal) {
        return !Intrinsics.areEqual(bigDecimal, BigDecimal.ZERO);
    }

    public final BigDecimal toBigDecimal(boolean z) {
        BigDecimal bigDecimal;
        String str;
        if (z) {
            bigDecimal = BigDecimal.ONE;
            str = "ONE";
        } else {
            bigDecimal = BigDecimal.ZERO;
            str = "ZERO";
        }
        Intrinsics.checkNotNullExpressionValue(bigDecimal, str);
        return bigDecimal;
    }

    public final BigDecimal pow(BigDecimal bigDecimal, BigDecimal bigDecimal2) {
        int signum = bigDecimal2.signum();
        BigDecimal valueOf = BigDecimal.valueOf(signum);
        Intrinsics.checkNotNullExpressionValue(valueOf, "valueOf(this.toLong())");
        BigDecimal multiply = bigDecimal2.multiply(valueOf);
        Intrinsics.checkNotNullExpressionValue(multiply, "multiply(...)");
        BigDecimal bigDecimal3 = BigDecimal.ONE;
        BigDecimal remainder = multiply.remainder(bigDecimal3);
        BigDecimal multiply2 = bigDecimal.pow(multiply.subtract(remainder).intValueExact(), this.mathContext).multiply(new BigDecimal(Math.pow(bigDecimal.doubleValue(), remainder.doubleValue())), this.mathContext);
        if (signum == -1) {
            multiply2 = bigDecimal3.divide(multiply2, this.mathContext.getPrecision(), RoundingMode.HALF_UP);
        }
        Intrinsics.checkNotNull(multiply2);
        return multiply2;
    }
}
