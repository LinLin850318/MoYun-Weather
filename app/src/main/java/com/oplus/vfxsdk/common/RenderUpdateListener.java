package com.oplus.vfxsdk.common;

import android.util.Log;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class RenderUpdateListener {
    public final String TAG;
    public final ConcurrentHashMap animEndListenerMap;
    public final Function0 flush;
    public final CopyOnWriteArrayList listeners;
    public final CopyOnWriteArrayList playingAnim;

    public RenderUpdateListener(Function0 flush) {
        Intrinsics.checkNotNullParameter(flush, "flush");
        this.flush = flush;
        this.TAG = "VFX:RenderUpdateListener";
        this.listeners = new CopyOnWriteArrayList();
        this.playingAnim = new CopyOnWriteArrayList();
        this.animEndListenerMap = new ConcurrentHashMap();
    }

    public final CopyOnWriteArrayList getPlayingAnim() {
        return this.playingAnim;
    }

    public final ConcurrentHashMap getAnimEndListenerMap() {
        return this.animEndListenerMap;
    }

    public final void addUpdate(final Animator listener) {
        Intrinsics.checkNotNullParameter(listener, "listener");
        if (this.listeners.contains(listener)) {
            return;
        }
        String name = listener.getData().getName();
        this.listeners.add(listener);
        this.playingAnim.add(listener);
        if (this.animEndListenerMap.containsKey(name)) {
            return;
        }
        AnimEndListener animEndListener = new AnimEndListener() { // from class: com.oplus.vfxsdk.common.RenderUpdateListener$addUpdate$animEndListener$1
            @Override // com.oplus.vfxsdk.common.AnimEndListener
            public void onEnd() {
                String str;
                str = RenderUpdateListener.this.TAG;
                Log.d(str, "AnimEndListener onEnd: " + listener.getData().getName() + " end");
                RenderUpdateListener.this.getPlayingAnim().remove(listener);
                RenderUpdateListener.this.getAnimEndListenerMap().remove(listener.getData().getName());
                listener.removeAnimEndListener(this);
            }
        };
        this.animEndListenerMap.put(name, animEndListener);
        listener.addAnimEndListener(animEndListener);
    }

    public final void removeUpdate(Animator listener) {
        Intrinsics.checkNotNullParameter(listener, "listener");
        this.listeners.remove(listener);
        AnimEndListener animEndListener = (AnimEndListener) this.animEndListenerMap.get(listener.getData().getName());
        if (animEndListener != null) {
            listener.removeAnimEndListener(animEndListener);
        }
        this.animEndListenerMap.remove(listener.getData().getName());
        this.playingAnim.remove(listener);
    }
}
