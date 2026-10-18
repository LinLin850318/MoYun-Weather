package com.oplusos.gdxlite.rebound;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class SpringSystem extends BaseSpringSystem {
    public static SpringSystem create() {
        return new SpringSystem(AndroidSpringLooperFactory.createSpringLooper());
    }

    public SpringSystem(SpringLooper springLooper) {
        super(springLooper);
    }
}
