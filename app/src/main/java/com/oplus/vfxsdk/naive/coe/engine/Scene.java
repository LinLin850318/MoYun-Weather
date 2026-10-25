package com.oplus.vfxsdk.naive.coe.engine;

import java.util.ArrayList;

/* loaded from: classes.dex */
public class Scene {
    public final ArrayList mRetainedObjects = new ArrayList();
    public final Object mLock = new Object();
    public final ThreadLocal mTls = new ThreadLocal();
    public int SceneObjectCount = 0;

    public boolean addComponent(NativeObject nativeObject) {
        boolean add;
        this.SceneObjectCount++;
        synchronized (this.mLock) {
            add = this.mRetainedObjects.add(nativeObject);
        }
        return add;
    }

    public void removeAllComponents() {
        synchronized (this.mLock) {
            try {
                ArrayList arrayList = this.mRetainedObjects;
                int size = arrayList.size();
                int i = 0;
                while (i < size) {
                    Object obj = arrayList.get(i);
                    i++;
                    this.SceneObjectCount--;
                    ((NativeObject) obj).release();
                }
                this.mRetainedObjects.clear();
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void bind() {
        this.mTls.set("StartLoading");
    }

    public boolean inBinding() {
        return this.mTls.get() == "StartLoading";
    }

    public void unbind() {
        this.mTls.remove();
    }
}
