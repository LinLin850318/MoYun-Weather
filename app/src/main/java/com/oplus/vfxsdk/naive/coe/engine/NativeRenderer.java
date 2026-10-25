package com.oplus.vfxsdk.naive.coe.engine;

/* loaded from: classes4.dex */
public class NativeRenderer extends NativeObject {
    public Material material;
    public Mesh mesh;
    public int sortingOrder;
    public Transform transform;
    public boolean enable = true;
    public PostProcessor postProcessor = null;
    public ParticleEmitter particleEmitter = null;

    private static native void nativeAddComponent(long j, long j2);

    private static native void nativeAddParticleEffect(long j, long j2);

    private static native void nativeEnable(long j, boolean z);

    private static native long nativeInit(long j, int i);

    private static native void nativeRemoveComponent(long j, long j2);

    private static native void nativeSetMaterial(long j, long j2);

    private static native void nativeSetMesh(long j, long j2);

    private static native void nativeSetParticleEmitter(long j, long j2);

    private static native void nativeSetPostProcessor(long j, long j2);

    private static native void nativeSetSortingOrder(long j, int i);

    private static native void nativeSetTransform(long j, long j2);

    public NativeRenderer(NativeEngine nativeEngine, int i) {
        this.sortingOrder = 0;
        if (nativeEngine == null) {
            return;
        }
        synchronized (nativeEngine.mLock) {
            try {
                this.mEngine = nativeEngine;
                if (nativeEngine.CheckHandle()) {
                    this.mNativeHandle = nativeInit(this.mEngine.mNativeHandle, i);
                }
                this.mEngine.setNativeObjectLocked(this);
            } catch (Throwable th) {
                throw th;
            }
        }
        setEnable(true);
        setMesh(new Mesh(this.mEngine, Mesh.quadMesh));
        setTransform(new Transform(this.mEngine));
        setMaterial(new Material(this.mEngine));
        this.sortingOrder = i;
    }

    public void setSortingOrder(int i) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeSetSortingOrder(j, i);
                this.sortingOrder = i;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setEnable(boolean z) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j == 0) {
                    return;
                }
                nativeEnable(j, z);
                this.enable = z;
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void enableBlend(int i, boolean z) {
        synchronized (this.mLock) {
            try {
                Pass pass = this.material.getPass(i);
                if (pass != null) {
                    pass.setEnableBlend(z);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void enableBlend(boolean z) {
        enableBlend(this.material.getPassCount() - 1, z);
    }

    public void setBlendSrcFactor(int i, int i2) {
        synchronized (this.mLock) {
            try {
                Pass pass = this.material.getPass(i);
                if (pass != null) {
                    pass.setBlendSrcFactor(i2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBlendSrcFactor(int i) {
        setBlendSrcFactor(this.material.getPassCount() - 1, i);
    }

    public void setBlendDstFactor(int i, int i2) {
        synchronized (this.mLock) {
            try {
                Pass pass = this.material.getPass(i);
                if (pass != null) {
                    pass.setBlendDstFactor(i2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public void setBlendDstFactor(int i) {
        setBlendDstFactor(this.material.getPassCount() - 1, i);
    }

    public void setMaterial(Material material) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && material != null) {
                    long j2 = material.mNativeHandle;
                    if (j2 != 0) {
                        nativeSetMaterial(j, j2);
                        this.material = material;
                    }
                }
            } finally {
            }
        }
    }

    public Material getMaterial() {
        return this.material;
    }

    public void setMesh(Mesh mesh) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && mesh != null) {
                    long j2 = mesh.mNativeHandle;
                    if (j2 != 0) {
                        nativeSetMesh(j, j2);
                        this.mesh = mesh;
                    }
                }
            } finally {
            }
        }
    }

    public Mesh getMesh() {
        return this.mesh;
    }

    public void setTransform(Transform transform) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && transform != null) {
                    long j2 = transform.mNativeHandle;
                    if (j2 != 0) {
                        nativeSetTransform(j, j2);
                        this.transform = transform;
                    }
                }
            } finally {
            }
        }
    }

    public Transform getTransform() {
        return this.transform;
    }

    public void setPostProcessor(PostProcessor postProcessor) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && postProcessor != null) {
                    long j2 = postProcessor.mNativeHandle;
                    if (j2 != 0) {
                        nativeSetPostProcessor(j, j2);
                        this.postProcessor = postProcessor;
                    }
                }
            } finally {
            }
        }
    }

    public PostProcessor getPostProcessor() {
        return this.postProcessor;
    }

    public void addComponent(NativeObject nativeObject) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && nativeObject != null) {
                    long j2 = nativeObject.mNativeHandle;
                    if (j2 != 0) {
                        nativeAddComponent(j, j2);
                    }
                }
            } finally {
            }
        }
    }

    public void removeComponent(NativeObject nativeObject) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && nativeObject != null) {
                    long j2 = nativeObject.mNativeHandle;
                    if (j2 != 0) {
                        nativeRemoveComponent(j, j2);
                    }
                }
            } finally {
            }
        }
    }

    public void setParticleEmitter(ParticleEmitter particleEmitter) {
        synchronized (this.mLock) {
            try {
                long j = this.mNativeHandle;
                if (j != 0 && particleEmitter != null) {
                    long j2 = particleEmitter.mNativeHandle;
                    if (j2 != 0) {
                        nativeSetParticleEmitter(j, j2);
                        this.particleEmitter = particleEmitter;
                    }
                }
            } finally {
            }
        }
    }

    public void addParticleEffect(ParticleEffect particleEffect) {
        synchronized (this) {
            try {
                if (this.mEngine.mNativeHandle == 0) {
                    return;
                }
                nativeAddParticleEffect(this.mNativeHandle, particleEffect.mNativeHandle);
            } catch (Throwable th) {
                throw th;
            }
        }
    }
}
