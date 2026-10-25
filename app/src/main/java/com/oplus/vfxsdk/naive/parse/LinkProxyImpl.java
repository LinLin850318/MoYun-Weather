package com.oplus.vfxsdk.naive.parse;

import com.oplus.vfxsdk.common.Animator;
import com.oplus.vfxsdk.common.api.ILinkProxy;
import com.oplus.vfxsdk.common.api.IPlayer;
import com.oplus.vfxsdk.naive.coe.engine.BaseRenderer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class LinkProxyImpl implements ILinkProxy {
    public final Map notifiers;
    public final HashMap playMap;

    public LinkProxyImpl(ArrayList layers, HashMap playMap, Map notifiers) {
        Intrinsics.checkNotNullParameter(layers, "layers");
        Intrinsics.checkNotNullParameter(playMap, "playMap");
        Intrinsics.checkNotNullParameter(notifiers, "notifiers");
        this.playMap = playMap;
        this.notifiers = notifiers;
        int size = layers.size();
        int i = 0;
        while (i < size) {
            Object obj = layers.get(i);
            i++;
            HashMap<String, Animator> animators = ((BaseRenderer) obj).getAnimators();
            if (animators != null) {
                for (Map.Entry<String, Animator> entry : animators.entrySet()) {
                    this.playMap.put(Integer.valueOf(entry.getValue().getData().getId()), entry.getValue());
                }
            }
        }
    }

    public final void bindAnimators(ConcurrentHashMap animators) {
        Intrinsics.checkNotNullParameter(animators, "animators");
        for (Object o : animators.entrySet()) {
            Map.Entry entry = (Map.Entry) o;
            this.playMap.put(Integer.valueOf(((Animator) entry.getValue()).getData().getId()), entry.getValue());
        }
    }

    @Override // com.oplus.vfxsdk.common.api.ILinkProxy
    public IPlayer getById(int i) {
        return (IPlayer) this.playMap.get(Integer.valueOf(i));
    }

    @Override // com.oplus.vfxsdk.common.api.ILinkProxy
    public void notify(String key, String str) {
        Intrinsics.checkNotNullParameter(key, "key");
        List list = (List) this.notifiers.get(key);
        if (list != null) {
            Iterator it = list.iterator();
            while (it.hasNext()) {
                ((Function1) it.next()).invoke(str == null ? "" : str);
            }
        }
    }
}
