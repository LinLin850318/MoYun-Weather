package com.oplus.weather.ktx;

import android.os.LocaleList;
import java.util.Locale;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final class LocaleExtKt {
    public static final Locale getDefaultLocale() {
        Locale locale = LocaleList.getDefault().get(0);
        Intrinsics.checkNotNull(locale);
        return locale;
    }
}
