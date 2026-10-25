package com.oplus.vfxsdk.naive.coe.engine;

import com.oplus.weather.service.room.entities.AirQuality;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.jvm.JvmStatic;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class Material extends NativeObject {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    public ArrayList passList;
    public final ConcurrentLinkedQueue pendingParameters;

    /* JADX INFO: Access modifiers changed from: private */
    @JvmStatic
    public static final native void nativeAddPass(long j, long j2);

    @JvmStatic
    public static final native long nativeInit(long j);

    /* JADX INFO: Access modifiers changed from: private */
    @JvmStatic
    public static final native <T> void nativeSetProperty(long j, String str, T[] tArr, long j2);

    /* JADX INFO: Access modifiers changed from: private */
    @JvmStatic
    public static final native void nativeSetPropertyBatch(long j, ArrayList<ParameterEntry<?>> arrayList, long j2);

    public Material(NativeEngine engine) {
        Intrinsics.checkNotNullParameter(engine, "engine");
        this.passList = new ArrayList();
        this.pendingParameters = new ConcurrentLinkedQueue();
        Object mLock = engine.mLock;
        Intrinsics.checkNotNullExpressionValue(mLock, "mLock");
        synchronized (mLock) {
            try {
                this.mEngine = engine;
                if (engine.CheckHandle()) {
                    this.mNativeHandle = INSTANCE.nativeInit(this.mEngine.mNativeHandle);
                }
                this.mEngine.setNativeObjectLocked(this);
                Unit unit = Unit.INSTANCE;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public final int addPass(Pass pass) {
        Intrinsics.checkNotNullParameter(pass, "pass");
        Object mLock = this.mLock;
        Intrinsics.checkNotNullExpressionValue(mLock, "mLock");
        synchronized (mLock) {
            long j = this.mNativeHandle;
            if (j != 0) {
                long j2 = pass.mNativeHandle;
                if (j2 != 0) {
                    INSTANCE.nativeAddPass(j, j2);
                    this.passList.add(pass);
                    pass.setAttachedMaterial(this);
                    return this.passList.size() - 1;
                }
            }
            return -1;
        }
    }

    public final Pass getPass(int index) {
        if (index < 0 || index >= this.passList.size()) {
            return null;
        }
        return (Pass) this.passList.get(index);
    }

    public final int getPassCount() {
        return this.passList.size();
    }

    public void setParameter(int passIndex, String paraName, Object... values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        Object mLock = this.mLock;
        Intrinsics.checkNotNullExpressionValue(mLock, "mLock");
        synchronized (mLock) {
            if (this.mNativeHandle != 0 && CheckEngine()) {
                INSTANCE.nativeSetProperty(this.mNativeHandle, paraName, values, this.mEngine.mNativeHandle);
                Unit unit = Unit.INSTANCE;
            }
        }
    }

    public void setParameterCache(int passIndex, String paraName, Object... values) {
        Intrinsics.checkNotNullParameter(paraName, "paraName");
        Intrinsics.checkNotNullParameter(values, "values");
        Object mLock = this.mLock;
        Intrinsics.checkNotNullExpressionValue(mLock, "mLock");
        synchronized (mLock) {
            if (this.mNativeHandle != 0 && CheckEngine()) {
                this.pendingParameters.add(new ParameterEntry(passIndex, paraName, values));
            }
        }
    }

    public final void flush() {
        Object mLock = this.mLock;
        Intrinsics.checkNotNullExpressionValue(mLock, "mLock");
        synchronized (mLock) {
            if (this.mNativeHandle != 0 && CheckEngine() && !this.pendingParameters.isEmpty()) {
                ArrayList arrayList = new ArrayList(this.pendingParameters);
                this.pendingParameters.clear();
                INSTANCE.nativeSetPropertyBatch(this.mNativeHandle, arrayList, this.mEngine.mNativeHandle);
                Unit unit = Unit.INSTANCE;
            }
        }
    }

    public void setRenderTexture(RenderTexture renderTexture, int passIndex) {
        Intrinsics.checkNotNullParameter(renderTexture, "renderTexture");
        Pass pass = getPass(passIndex);
        if (pass != null) {
            pass.setRenderTexture(renderTexture);
        }
    }

    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public final void nativeAddPass(long j, long j2) {
            Material.nativeAddPass(j, j2);
        }

        public final long nativeInit(long j) {
            return Material.nativeInit(j);
        }

        public final void nativeSetProperty(long j, String str, Object[] objArr, long j2) {
            Material.nativeSetProperty(j, str, objArr, j2);
        }

        public final void nativeSetPropertyBatch(long j, ArrayList arrayList, long j2) {
            Material.nativeSetPropertyBatch(j, arrayList, j2);
        }

        public Companion() {
        }
    }
}
