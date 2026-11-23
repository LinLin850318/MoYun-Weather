package com.oplusos.gdxlite.rebound;

public class SpringSystem extends BaseSpringSystem {
    public static SpringSystem create() {
        return new SpringSystem(AndroidSpringLooperFactory.createSpringLooper());
    }

    public SpringSystem(SpringLooper springLooper) {
        super(springLooper);
    }
}
