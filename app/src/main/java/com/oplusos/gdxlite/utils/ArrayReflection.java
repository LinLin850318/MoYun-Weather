package com.oplusos.gdxlite.utils;

public abstract class ArrayReflection {
    public static Object newInstance(Class cls, int i) {
        return java.lang.reflect.Array.newInstance((Class<?>) cls, i);
    }
}
