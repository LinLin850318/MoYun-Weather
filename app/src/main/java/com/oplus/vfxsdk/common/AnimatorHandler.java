package com.oplus.vfxsdk.common;

import android.view.Choreographer;
import java.util.ArrayList;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class AnimatorHandler {
    public long lastTime;
    public boolean playing;
    public final String TAG = "AnimatorHandler";
    public ArrayList frameListeners = new ArrayList();
    public final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() { // from class: com.oplus.vfxsdk.common.AnimatorHandler$frameCallback$1
        @Override // android.view.Choreographer.FrameCallback
        public void doFrame(long j) {
            long j2;
            boolean z;
            long currentTimeMillis = System.currentTimeMillis();
            j2 = AnimatorHandler.this.lastTime;
            AnimatorHandler.this.onDrawFrame(currentTimeMillis - j2);
            z = AnimatorHandler.this.playing;
            if (z) {
                Choreographer.getInstance().postFrameCallback(this);
            }
        }
    };

    public final void registerFrameListener(FrameListener listener) {
        Intrinsics.checkNotNullParameter(listener, "listener");
        this.frameListeners.add(listener);
    }

    public final void onDrawFrame(long j) {
        ArrayList arrayList = this.frameListeners;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            Object obj = arrayList.get(i);
            i++;
            ((FrameListener) obj).doFrame(j);
        }
    }

    public final void stop() {
        this.playing = false;
        this.frameListeners.clear();
        Choreographer.getInstance().removeFrameCallback(this.frameCallback);
    }

    public final void play() {
        this.playing = true;
        this.lastTime = System.currentTimeMillis();
        Choreographer.getInstance().postFrameCallback(this.frameCallback);
    }

    public final void reset() {
        stop();
    }
}
