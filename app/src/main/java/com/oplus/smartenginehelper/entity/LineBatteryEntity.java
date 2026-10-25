package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class LineBatteryEntity extends ViewEntity {
    private static final String ISCHARGING = "ischanging";
    private static final String POWER = "power";
    private static final String VISIBILITY = "visibility";

    public LineBatteryEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "LinkBatteryViewEntity");
    }

    public final void setPower(int power) {
        OJson.put(getMJSONObject(), POWER, power);
    }

    public final void setIsChanging(boolean isChanging) {
        OJson.put(getMJSONObject(), ISCHARGING, isChanging);
    }

    public final void setVisibility(boolean visibility) {
        OJson.put(getMJSONObject(), "visibility", visibility);
    }
}
