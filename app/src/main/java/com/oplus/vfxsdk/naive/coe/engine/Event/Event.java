package com.oplus.vfxsdk.naive.coe.engine.Event;

import java.util.Arrays;

/* loaded from: classes.dex */
public class Event {
    public static final int ANIMATION = 10002;
    public static final int ANIMATION_END = 2;
    public static final int ANIMATION_START = 0;
    public static final int ANIMATION_UPDATE = 1;
    public static final int ANIMATION_UPDATE_WITH_VALUE = 3;
    public static final int BUFFER = 10004;
    public static final int COUNT = 20000;
    public static final int EXPRESSION = 10003;
    public static final int PARAM_BATCH_BINDING = 10007;
    public static final int PARAM_BINDING = 10006;
    public static final int TOUCH = 10001;
    public static final int UNIFORM = 10005;
    protected Object[] args;
    protected int type;

    public Event() {
    }

    public Event(int i, int i2) {
        this.type = i;
        this.args = new Object[i2];
    }

    public Event(int i, Object... objArr) {
        this.type = i;
        this.args = objArr == null ? new Object[0] : objArr;
    }

    public int getType() {
        return this.type;
    }

    public void setType(int i) {
        this.type = i;
    }

    public int getArgsCount() {
        return this.args.length;
    }

    public void setArgsCount(int i) {
        this.args = new Object[i];
    }

    public Object getArg(int i) {
        if (i < 0) {
            return null;
        }
        Object[] objArr = this.args;
        if (i < objArr.length) {
            return objArr[i];
        }
        return null;
    }

    public <T> T getArg(int i, Class<T> cls) {
        Object arg = getArg(i);
        if (cls.isPrimitive()) {
            cls = (Class<T>) getWrapperClass(cls);
        }
        if (arg == null || !cls.isInstance(arg)) {
            return null;
        }
        return cls.cast(arg);
    }

    public Object[] getAllArgs() {
        Object[] objArr = this.args;
        return Arrays.copyOf(objArr, objArr.length);
    }

    public void setArg(Object obj, int i) {
        if (i >= 0) {
            Object[] objArr = this.args;
            if (i < objArr.length) {
                objArr[i] = obj;
            }
        }
    }

    private Class<?> getWrapperClass(Class<?> cls) {
        if (cls == Integer.TYPE) {
            return Integer.class;
        }
        if (cls == Float.TYPE) {
            return Float.class;
        }
        if (cls == Boolean.TYPE) {
            return Boolean.class;
        }
        if (cls == Long.TYPE) {
            return Long.class;
        }
        if (cls == Double.TYPE) {
            return Double.class;
        }
        if (cls == Short.TYPE) {
            return Short.class;
        }
        if (cls == Byte.TYPE) {
            return Byte.class;
        }
        return cls == Character.TYPE ? Character.class : cls;
    }
}
