package com.coe.expr.internal;

import java.math.BigDecimal;
import java.util.List;

public abstract class Function {
    public abstract BigDecimal call(List list);
}
