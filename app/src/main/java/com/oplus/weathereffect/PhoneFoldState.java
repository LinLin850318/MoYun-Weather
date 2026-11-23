package com.oplus.weathereffect;

public enum PhoneFoldState {
    FOLDED(1),
    UNFOLD(2);

    public final int type;

    PhoneFoldState(int i) {
        this.type = i;
    }
}
