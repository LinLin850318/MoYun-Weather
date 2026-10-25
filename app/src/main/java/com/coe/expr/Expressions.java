package com.coe.expr;

import com.coe.expr.internal.Evaluator;
import com.coe.expr.internal.Expr;
import com.coe.expr.internal.Function;
import com.coe.expr.internal.Parser;
import com.coe.expr.internal.Scanner;
import com.oplus.smartenginehelper.ParserTag;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import kotlin.collections.CollectionsKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class Expressions {
    public final HashMap cacheExpr;
    public final Evaluator evaluator;

    public Expressions() {
        Evaluator evaluator = new Evaluator();
        this.evaluator = evaluator;
        this.cacheExpr = new HashMap();
        define("pi", 3.141592653589793d);
        define("e", 2.718281828459045d);
        evaluator.addFunction("abs", new Function() { // from class: com.coe.expr.Expressions.1
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("abs requires one argument");
                }
                BigDecimal abs = ((BigDecimal) CollectionsKt.first(arguments)).abs();
                Intrinsics.checkNotNullExpressionValue(abs, "abs(...)");
                return abs;
            }
        });
        evaluator.addFunction("acos", new Function() { // from class: com.coe.expr.Expressions.2
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("acos requires one argument");
                }
                return new BigDecimal(Math.acos(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("acosh", new Function() { // from class: com.coe.expr.Expressions.3
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("acosh requires one argument");
                }
                return new BigDecimal(Math.log(((BigDecimal) CollectionsKt.first(arguments)).doubleValue() + Math.sqrt(Math.pow(((BigDecimal) CollectionsKt.first(arguments)).doubleValue(), 2) - 1)));
            }
        });
        evaluator.addFunction("asin", new Function() { // from class: com.coe.expr.Expressions.4
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("asin requires one argument");
                }
                return new BigDecimal(Math.asin(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("asinh", new Function() { // from class: com.coe.expr.Expressions.5
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("asinh requires one argument");
                }
                return new BigDecimal(Math.log(((BigDecimal) CollectionsKt.first(arguments)).doubleValue() + Math.sqrt(Math.pow(((BigDecimal) CollectionsKt.first(arguments)).doubleValue(), 2) + 1)));
            }
        });
        evaluator.addFunction("atan", new Function() { // from class: com.coe.expr.Expressions.6
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("atan requires one argument");
                }
                return new BigDecimal(Math.atan(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("atanh", new Function() { // from class: com.coe.expr.Expressions.7
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("atanh requires one argument");
                }
                double d2 = 1;
                return new BigDecimal(Math.log((((BigDecimal) CollectionsKt.first(arguments)).doubleValue() + d2) / (d2 - ((BigDecimal) CollectionsKt.first(arguments)).doubleValue())) * 0.5d);
            }
        });
        evaluator.addFunction("cbrt", new Function() { // from class: com.coe.expr.Expressions.8
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("cbrt requires one argument");
                }
                return new BigDecimal(Math.cbrt(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("ceil", new Function() { // from class: com.coe.expr.Expressions.9
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("ceil requires one argument");
                }
                BigDecimal scale = ((BigDecimal) CollectionsKt.first(arguments)).setScale(0, RoundingMode.CEILING);
                Intrinsics.checkNotNullExpressionValue(scale, "setScale(...)");
                return scale;
            }
        });
        evaluator.addFunction("cos", new Function() { // from class: com.coe.expr.Expressions.10
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("cos requires one argument");
                }
                return new BigDecimal(Math.cos(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("cosh", new Function() { // from class: com.coe.expr.Expressions.11
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("cosh requires one argument");
                }
                return new BigDecimal(Math.cosh(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("exp", new Function() { // from class: com.coe.expr.Expressions.12
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("exp requires one argument");
                }
                return new BigDecimal(Math.exp(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("expm1", new Function() { // from class: com.coe.expr.Expressions.13
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("expm1 requires one argument");
                }
                return new BigDecimal(Math.expm1(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("floor", new Function() { // from class: com.coe.expr.Expressions.14
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("floor requires one argument");
                }
                BigDecimal scale = ((BigDecimal) CollectionsKt.first(arguments)).setScale(0, RoundingMode.FLOOR);
                Intrinsics.checkNotNullExpressionValue(scale, "setScale(...)");
                return scale;
            }
        });
        evaluator.addFunction("ln", new Function() { // from class: com.coe.expr.Expressions.15
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("ln requires one argument");
                }
                return new BigDecimal(Math.log(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("log10", new Function() { // from class: com.coe.expr.Expressions.16
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("log10 requires one argument");
                }
                return new BigDecimal(Math.log10(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("log2", new Function() { // from class: com.coe.expr.Expressions.17
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("log2 requires one argument");
                }
                return new BigDecimal(Math.log(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()) / Math.log(2.0d));
            }
        });
        evaluator.addFunction("log1p", new Function() { // from class: com.coe.expr.Expressions.18
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("log1p requires one argument");
                }
                return new BigDecimal(Math.log1p(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("not", new Function() { // from class: com.coe.expr.Expressions.19
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("not requires one argument");
                }
                Object first = CollectionsKt.first(arguments);
                BigDecimal ZERO = BigDecimal.ZERO;
                if (!Intrinsics.areEqual(first, ZERO)) {
                    Intrinsics.checkNotNullExpressionValue(ZERO, "ZERO");
                    return ZERO;
                }
                BigDecimal ONE = BigDecimal.ONE;
                Intrinsics.checkNotNullExpressionValue(ONE, "ONE");
                return ONE;
            }
        });
        evaluator.addFunction("round", new Function() { // from class: com.coe.expr.Expressions.20
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (!CollectionsKt.listOf((Object[]) new Integer[]{1, 2}).contains(Integer.valueOf(arguments.size()))) {
                    throw new ExpressionException("round requires either one or two arguments");
                }
                BigDecimal scale = ((BigDecimal) CollectionsKt.first(arguments)).setScale(arguments.size() == 2 ? ((BigDecimal) CollectionsKt.last(arguments)).intValue() : 0, RoundingMode.HALF_UP);
                Intrinsics.checkNotNullExpressionValue(scale, "setScale(...)");
                return scale;
            }
        });
        evaluator.addFunction("sign", new Function() { // from class: com.coe.expr.Expressions.21
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("sign requires one argument");
                }
                BigDecimal bigDecimal = (BigDecimal) CollectionsKt.first(arguments);
                BigDecimal ZERO = BigDecimal.ZERO;
                if (bigDecimal.compareTo(ZERO) > 0) {
                    BigDecimal ONE = BigDecimal.ONE;
                    Intrinsics.checkNotNullExpressionValue(ONE, "ONE");
                    return ONE;
                }
                if (((BigDecimal) CollectionsKt.first(arguments)).compareTo(ZERO) < 0) {
                    return new BigDecimal(-1);
                }
                Intrinsics.checkNotNullExpressionValue(ZERO, "ZERO");
                return ZERO;
            }
        });
        evaluator.addFunction("sin", new Function() { // from class: com.coe.expr.Expressions.22
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("sin requires one argument");
                }
                return new BigDecimal(Math.sin(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("sinh", new Function() { // from class: com.coe.expr.Expressions.23
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("sinh requires one argument");
                }
                return new BigDecimal(Math.sinh(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("sqrt", new Function() { // from class: com.coe.expr.Expressions.24
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("sqrt requires one argument");
                }
                return new BigDecimal(Math.sqrt(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("tan", new Function() { // from class: com.coe.expr.Expressions.25
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("tan requires one argument");
                }
                return new BigDecimal(Math.tan(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("tanh", new Function() { // from class: com.coe.expr.Expressions.26
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("tanh requires one argument");
                }
                return new BigDecimal(Math.tanh(((BigDecimal) CollectionsKt.first(arguments)).doubleValue()));
            }
        });
        evaluator.addFunction("trunc", new Function() { // from class: com.coe.expr.Expressions.27
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.size() != 1) {
                    throw new ExpressionException("trunc requires one argument");
                }
                BigDecimal scale = ((BigDecimal) CollectionsKt.first(arguments)).setScale(0, RoundingMode.DOWN);
                Intrinsics.checkNotNullExpressionValue(scale, "setScale(...)");
                return scale;
            }
        });
        evaluator.addFunction("sum", new Function() { // from class: com.coe.expr.Expressions.28
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.isEmpty()) {
                    throw new ExpressionException("sum requires at least one argument");
                }
                Iterator it = arguments.iterator();
                if (!it.hasNext()) {
                    throw new UnsupportedOperationException("Empty collection can't be reduced.");
                }
                Object next = it.next();
                while (it.hasNext()) {
                    next = ((BigDecimal) next).add((BigDecimal) it.next());
                    Intrinsics.checkNotNullExpressionValue(next, "add(...)");
                }
                return (BigDecimal) next;
            }
        });
        evaluator.addFunction(ParserTag.TAG_MIN, new Function() { // from class: com.coe.expr.Expressions.29
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.isEmpty()) {
                    throw new ExpressionException("min requires at least one argument");
                }
                Comparable minOrNull = null;
                for (Object arg : arguments) {
                    Comparable c = (Comparable) arg;
                    if (minOrNull == null || c.compareTo(minOrNull) < 0) minOrNull = c;
                }
                Intrinsics.checkNotNull(minOrNull);
                return (BigDecimal) minOrNull;
            }
        });
        evaluator.addFunction(ParserTag.TAG_MAX, new Function() { // from class: com.coe.expr.Expressions.30
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.isEmpty()) {
                    throw new ExpressionException("max requires at least one argument");
                }
                Comparable maxOrNull = null;
                for (Object arg : arguments) {
                    Comparable c = (Comparable) arg;
                    if (maxOrNull == null || c.compareTo(maxOrNull) > 0) maxOrNull = c;
                }
                Intrinsics.checkNotNull(maxOrNull);
                return (BigDecimal) maxOrNull;
            }
        });
        evaluator.addFunction("if", new Function() { // from class: com.coe.expr.Expressions.31
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                return !Intrinsics.areEqual((BigDecimal) arguments.get(0), BigDecimal.ZERO) ? (BigDecimal) arguments.get(1) : (BigDecimal) arguments.get(2);
            }
        });
        evaluator.addFunction("random", new Function() { // from class: com.coe.expr.Expressions.32
            @Override // com.coe.expr.internal.Function
            public BigDecimal call(List arguments) {
                BigDecimal bigDecimal;
                Intrinsics.checkNotNullParameter(arguments, "arguments");
                if (arguments.isEmpty() || ((BigDecimal) CollectionsKt.first(arguments)).compareTo(BigDecimal.ZERO) == 0) {
                    bigDecimal = BigDecimal.ONE;
                } else {
                    bigDecimal = (BigDecimal) CollectionsKt.first(arguments);
                }
                BigDecimal scale = new BigDecimal(Math.random()).multiply(bigDecimal).setScale(Expressions.this.evaluator.getMathContext$coeexpr_1_1_0_release().getPrecision(), Expressions.this.evaluator.getMathContext$coeexpr_1_1_0_release().getRoundingMode());
                Intrinsics.checkNotNullExpressionValue(scale, "setScale(...)");
                return scale;
            }
        });
    }

    public final Expressions define(String name, double d2) {
        Intrinsics.checkNotNullParameter(name, "name");
        define(name, String.valueOf(d2));
        return this;
    }

    public final Expressions define(String name, String expression) {
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(expression, "expression");
        this.evaluator.define(name, parse(expression));
        return this;
    }

    public final BigDecimal evalWithCache(String expression) {
        Intrinsics.checkNotNullParameter(expression, "expression");
        return this.evaluator.eval(getCacheExpr(expression));
    }

    public final Expr parse(String str) {
        return parse(scan(str));
    }

    public final Expr parse(List list) {
        return new Parser(list).parse();
    }

    public final List scan(String str) {
        return new Scanner(str, this.evaluator.getMathContext$coeexpr_1_1_0_release()).scanTokens();
    }

    public final Expr getCacheExpr(String str) {
        if (this.cacheExpr.get(str) != null) {
            Object obj = this.cacheExpr.get(str);
            Intrinsics.checkNotNull(obj);
            return (Expr) obj;
        }
        Expr parse = parse(str);
        this.cacheExpr.put(str, parse);
        return parse;
    }
}
