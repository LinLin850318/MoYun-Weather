package com.oplus.vfxsdk.common.perf;

import java.util.ArrayList;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public final class FileStat {
    public int fileSize;
    public int loadAnimatorTime;
    public int loadFileOpenTime;
    public int loadGLResourceTime;
    public int loadPrepareTime;
    public int loadProtocolTime;
    public int loadTime;
    public String fileName = "";
    public ArrayList loadImgTime = new ArrayList();
    public final ArrayList playAnim = new ArrayList();

    public final void setFileName(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.fileName = str;
    }

    public final void setFileSize(int i) {
        this.fileSize = i;
    }

    public final void setLoadTime(int i) {
        this.loadTime = i;
    }

    public final void setLoadPrepareTime(int i) {
        this.loadPrepareTime = i;
    }

    public final void setLoadFileOpenTime(int i) {
        this.loadFileOpenTime = i;
    }

    public final void setLoadProtocolTime(int i) {
        this.loadProtocolTime = i;
    }

    public final int getLoadGLResourceTime() {
        return this.loadGLResourceTime;
    }

    public final void setLoadGLResourceTime(int i) {
        this.loadGLResourceTime = i;
    }

    public final ArrayList getLoadImgTime() {
        return this.loadImgTime;
    }

    public final int getLoadAnimatorTime() {
        return this.loadAnimatorTime;
    }

    public final void setLoadAnimatorTime(int i) {
        this.loadAnimatorTime = i;
    }

    public final ArrayList getPlayAnim() {
        return this.playAnim;
    }
}
