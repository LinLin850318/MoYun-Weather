package com.coe.expr.internal;

import com.coe.expr.ExpressionException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import kotlin.Pair;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class Parser {
    public int current;
    public final List tokens;

    public Parser(List tokens) {
        Intrinsics.checkNotNullParameter(tokens, "tokens");
        this.tokens = tokens;
    }

    public final Expr parse() {
        Expr expression = expression();
        if (isAtEnd()) {
            return expression;
        }
        throw new ExpressionException("Expected end of expression, found '" + peek().getLexeme() + '\'');
    }

    public final Expr expression() {
        return assignment();
    }

    public final Expr assignment() {
        Expr or = or();
        if (!match(TokenType.ASSIGN)) {
            return or;
        }
        Expr assignment = assignment();
        if (or instanceof VariableExpr) {
            return new AssignExpr(((VariableExpr) or).getName(), assignment);
        }
        throw new ExpressionException("Invalid assignment target");
    }

    public final Expr or() {
        Expr and = and();
        while (match(TokenType.BAR_BAR)) {
            and = new LogicalExpr(and, previous(), and());
        }
        return and;
    }

    public final Expr and() {
        Expr equality = equality();
        while (match(TokenType.AMP_AMP)) {
            equality = new LogicalExpr(equality, previous(), equality());
        }
        return equality;
    }

    public final Expr equality() {
        Expr comparison = comparison();
        while (match(TokenType.EQUAL_EQUAL, TokenType.NOT_EQUAL)) {
            comparison = new BinaryExpr(comparison, previous(), comparison());
        }
        return comparison;
    }

    public final Expr comparison() {
        Expr addition = addition();
        while (match(TokenType.GREATER, TokenType.GREATER_EQUAL, TokenType.LESS, TokenType.LESS_EQUAL)) {
            addition = new BinaryExpr(addition, previous(), addition());
        }
        return addition;
    }

    public final Expr addition() {
        Expr multiplication = multiplication();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            multiplication = new BinaryExpr(multiplication, previous(), multiplication());
        }
        return multiplication;
    }

    public final Expr multiplication() {
        Expr unary = unary();
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.MODULO)) {
            unary = new BinaryExpr(unary, previous(), unary());
        }
        return unary;
    }

    public final Expr unary() {
        if (match(TokenType.MINUS)) {
            return new UnaryExpr(previous(), unary());
        }
        return sqrt();
    }

    public final Expr sqrt() {
        if (match(TokenType.SQUARE_ROOT)) {
            return new UnaryExpr(previous(), unary());
        }
        return exponent();
    }

    public final Expr exponent() {
        Expr call = call();
        return match(TokenType.EXPONENT) ? new BinaryExpr(call, previous(), unary()) : call;
    }

    /* JADX WARN: Code restructure failed: missing block: B:10:0x0044, code lost:
    
        return new com.coe.expr.internal.CallExpr(r0.getLexeme(), r1);
     */
    /* JADX WARN: Code restructure failed: missing block: B:4:0x001f, code lost:
    
        if (check(com.coe.expr.internal.TokenType.RIGHT_PAREN) == false) goto L6;
     */
    /* JADX WARN: Code restructure failed: missing block: B:5:0x0021, code lost:
    
        r1.add(expression());
     */
    /* JADX WARN: Code restructure failed: missing block: B:6:0x0032, code lost:
    
        if (match(com.coe.expr.internal.TokenType.COMMA) != false) goto L13;
     */
    /* JADX WARN: Code restructure failed: missing block: B:9:0x0034, code lost:
    
        consume(com.coe.expr.internal.TokenType.RIGHT_PAREN, "Expected ')' after function arguments");
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final Expr call() {
        if (matchTwo(TokenType.IDENTIFIER, TokenType.LEFT_PAREN)) {
            Token token = (Token) previousTwo().getFirst();
            ArrayList<Expr> arrayList = new ArrayList<>();
            if (!check(TokenType.RIGHT_PAREN)) {
                arrayList.add(expression());
                while (match(TokenType.COMMA)) {
                    arrayList.add(expression());
                }
            }
            consume(TokenType.RIGHT_PAREN, "Expected ')' after function arguments");
            return new CallExpr(token.getLexeme(), arrayList);
        }
        return primary();
    }

    public final Expr primary() {
        if (match(TokenType.NUMBER)) {
            Object literal = previous().getLiteral();
            Intrinsics.checkNotNull(literal, "null cannot be cast to non-null type java.math.BigDecimal");
            return new LiteralExpr((BigDecimal) literal);
        }
        if (match(TokenType.IDENTIFIER)) {
            return new VariableExpr(previous());
        }
        if (match(TokenType.LEFT_PAREN)) {
            Expr expression = expression();
            consume(TokenType.RIGHT_PAREN, "Expected ')' after '" + previous().getLexeme() + "'.");
            return new GroupingExpr(expression);
        }
        throw new ExpressionException("Expected expression after '" + previous().getLexeme() + "'.");
    }

    public final boolean match(TokenType... tokenTypeArr) {
        for (TokenType tokenType : tokenTypeArr) {
            if (check(tokenType)) {
                advance();
                return true;
            }
        }
        return false;
    }

    public final boolean matchTwo(TokenType tokenType, TokenType tokenType2) {
        int i = this.current;
        if (match(tokenType) && match(tokenType2)) {
            return true;
        }
        this.current = i;
        return false;
    }

    public final boolean check(TokenType tokenType) {
        return !isAtEnd() && peek().getType() == tokenType;
    }

    public final Token consume(TokenType tokenType, String str) {
        if (check(tokenType)) {
            return advance();
        }
        throw new ExpressionException(str);
    }

    public final Token advance() {
        if (!isAtEnd()) {
            this.current++;
        }
        return previous();
    }

    public final boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    public final Token peek() {
        return (Token) this.tokens.get(this.current);
    }

    public final Token previous() {
        return (Token) this.tokens.get(this.current - 1);
    }

    public final Pair previousTwo() {
        return new Pair(this.tokens.get(this.current - 2), this.tokens.get(this.current - 1));
    }
}
