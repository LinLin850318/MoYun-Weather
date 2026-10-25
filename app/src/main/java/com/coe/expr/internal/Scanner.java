package com.coe.expr.internal;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class Scanner {
    public int current;
    public final MathContext mathContext;
    public final String source;
    public int start;
    public final List tokens;

    public final boolean isAlpha(char c2) {
        if ('a' > c2 || c2 >= '{') {
            return ('A' <= c2 && c2 < '[') || c2 == '_';
        }
        return true;
    }

    public final boolean isDigit(char c2) {
        if (c2 != '.') {
            return '0' <= c2 && c2 < ':';
        }
        return true;
    }

    public Scanner(String source, MathContext mathContext) {
        Intrinsics.checkNotNullParameter(source, "source");
        Intrinsics.checkNotNullParameter(mathContext, "mathContext");
        this.source = source;
        this.mathContext = mathContext;
        this.tokens = new ArrayList();
    }

    public final List scanTokens() {
        while (!isAtEnd()) {
            scanToken();
        }
        this.tokens.add(new Token(TokenType.EOF, "", null));
        return this.tokens;
    }

    public final boolean isAtEnd() {
        return this.current >= this.source.length();
    }

    public final void scanToken() {
        this.start = this.current;
        char advance = advance();
        if (advance == ' ' || advance == '\r' || advance == '\t') {
            return;
        }
        if (advance == '+') {
            addToken(TokenType.PLUS);
            return;
        }
        if (advance == '-') {
            addToken(TokenType.MINUS);
            return;
        }
        if (advance == '*') {
            addToken(TokenType.STAR);
            return;
        }
        if (advance == '/') {
            addToken(TokenType.SLASH);
            return;
        }
        if (advance == '%') {
            addToken(TokenType.MODULO);
            return;
        }
        if (advance == '^') {
            addToken(TokenType.EXPONENT);
            return;
        }
        if (advance == 8730) {
            addToken(TokenType.SQUARE_ROOT);
            return;
        }
        if (advance == '=') {
            if (match('=')) {
                addToken(TokenType.EQUAL_EQUAL);
                return;
            } else {
                addToken(TokenType.ASSIGN);
                return;
            }
        }
        if (advance == '!') {
            if (match('=')) {
                addToken(TokenType.NOT_EQUAL);
                return;
            } else {
                ScannerKt.invalidToken(advance);
                return;
            }
        }
        if (advance == '>') {
            if (match('=')) {
                addToken(TokenType.GREATER_EQUAL);
                return;
            } else {
                addToken(TokenType.GREATER);
                return;
            }
        }
        if (advance == '<') {
            if (match('=')) {
                addToken(TokenType.LESS_EQUAL);
                return;
            } else {
                addToken(TokenType.LESS);
                return;
            }
        }
        if (advance == '|') {
            if (match('|')) {
                addToken(TokenType.BAR_BAR);
                return;
            } else {
                ScannerKt.invalidToken(advance);
                return;
            }
        }
        if (advance == '&') {
            if (match('&')) {
                addToken(TokenType.AMP_AMP);
                return;
            } else {
                ScannerKt.invalidToken(advance);
                return;
            }
        }
        if (advance == ',') {
            addToken(TokenType.COMMA);
            return;
        }
        if (advance == '(') {
            addToken(TokenType.LEFT_PAREN);
            return;
        }
        if (advance == ')') {
            addToken(TokenType.RIGHT_PAREN);
            return;
        }
        if (isDigit(advance)) {
            number();
        } else if (isAlpha(advance)) {
            identifier();
        } else {
            ScannerKt.invalidToken(advance);
        }
    }

    public final boolean isDigit(char c2, char c3, char c4) {
        if (isDigit(c2) || c2 == '.') {
            return true;
        }
        if (c2 == 'e' || c2 == 'E') {
            if (isDigit(c3)) {
                return isDigit(c4) || c4 == '+' || c4 == '-';
            }
            return false;
        }
        if (c2 == '+' || c2 == '-') {
            return (c3 == 'e' || c3 == 'E') && isDigit(c4);
        }
        return false;
    }

    public final void number() {
        while (isDigit(peek())) {
            advance();
        }
        if (isDigit(peek(), peekPrevious(), peekNext())) {
            advance();
            while (isDigit(peek(), peekPrevious(), peekNext())) {
                advance();
            }
        }
        String substring = this.source.substring(this.start, this.current);
        Intrinsics.checkNotNullExpressionValue(substring, "this as java.lang.String…ing(startIndex, endIndex)");
        addToken(TokenType.NUMBER, new BigDecimal(substring, this.mathContext));
    }

    public final void identifier() {
        while (isAlphaNumeric(peek())) {
            advance();
        }
        addToken(TokenType.IDENTIFIER);
    }

    public final char advance() {
        String str = this.source;
        int i = this.current;
        this.current = i + 1;
        return str.charAt(i);
    }

    public final char peek() {
        if (isAtEnd()) {
            return (char) 0;
        }
        return this.source.charAt(this.current);
    }

    public final char peekPrevious() {
        int i = this.current;
        if (i > 0) {
            return this.source.charAt(i - 1);
        }
        return (char) 0;
    }

    public final char peekNext() {
        if (this.current + 1 >= this.source.length()) {
            return (char) 0;
        }
        return this.source.charAt(this.current + 1);
    }

    public final boolean match(char c2) {
        if (isAtEnd() || this.source.charAt(this.current) != c2) {
            return false;
        }
        this.current++;
        return true;
    }

    public final void addToken(TokenType tokenType) {
        addToken(tokenType, null);
    }

    public final void addToken(TokenType tokenType, Object obj) {
        String substring = this.source.substring(this.start, this.current);
        Intrinsics.checkNotNullExpressionValue(substring, "this as java.lang.String…ing(startIndex, endIndex)");
        this.tokens.add(new Token(tokenType, substring, obj));
    }

    public final boolean isAlphaNumeric(char c2) {
        return isAlpha(c2) || isDigit(c2);
    }
}
