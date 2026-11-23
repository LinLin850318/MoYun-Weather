package com.oplus.vfxsdk.naive.coe.engine;

public class Message {
    private String name;
    private Object[] values;

    public Message(String str) {
        this.name = str;
    }

    public Message(String str, Object... objArr) {
        this.name = str;
        this.values = objArr;
    }
}
