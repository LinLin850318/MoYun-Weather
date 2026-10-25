package com.coe.expr.internal;

import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class Token {
    public final String lexeme;
    public final Object literal;
    public final TokenType type;

    public Token(TokenType type, String lexeme, Object obj) {
        Intrinsics.checkNotNullParameter(type, "type");
        Intrinsics.checkNotNullParameter(lexeme, "lexeme");
        this.type = type;
        this.lexeme = lexeme;
        this.literal = obj;
    }

    public final TokenType getType() {
        return this.type;
    }

    public final String getLexeme() {
        return this.lexeme;
    }

    public final Object getLiteral() {
        return this.literal;
    }

    public String toString() {
        return this.type.name() + ' ' + this.lexeme + ' ' + this.literal;
    }
}
