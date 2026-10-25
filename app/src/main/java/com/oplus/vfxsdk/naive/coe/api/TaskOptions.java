package com.oplus.vfxsdk.naive.coe.api;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class TaskOptions {
    public final boolean taskBindWithGLContext;
    public final long taskDelay;
    public final ExecutionType taskExecutionType;
    public final boolean taskMainContext;
    public final String taskName;
    public final long taskPeriod;
    public final int taskPriority;
    public final int taskRepeat;

    public TaskOptions() {
        this(null, 0, 0L, 0L, 0, null, false, false, 255, null);
    }

    public static /* synthetic */ TaskOptions copy$default(TaskOptions taskOptions, String str, int i, long j, long j2, int i2, ExecutionType executionType, boolean z, boolean z2, int i3, Object obj) {
        if ((i3 & 1) != 0) {
            str = taskOptions.taskName;
        }
        if ((i3 & 2) != 0) {
            i = taskOptions.taskPriority;
        }
        if ((i3 & 4) != 0) {
            j = taskOptions.taskDelay;
        }
        if ((i3 & 8) != 0) {
            j2 = taskOptions.taskPeriod;
        }
        if ((i3 & 16) != 0) {
            i2 = taskOptions.taskRepeat;
        }
        if ((i3 & 32) != 0) {
            executionType = taskOptions.taskExecutionType;
        }
        if ((i3 & 64) != 0) {
            z = taskOptions.taskBindWithGLContext;
        }
        if ((i3 & 128) != 0) {
            z2 = taskOptions.taskMainContext;
        }
        long j3 = j2;
        long j4 = j;
        return taskOptions.copy(str, i, j4, j3, i2, executionType, z, z2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getTaskName() {
        return this.taskName;
    }

    /* renamed from: component2, reason: from getter */
    public final int getTaskPriority() {
        return this.taskPriority;
    }

    /* renamed from: component3, reason: from getter */
    public final long getTaskDelay() {
        return this.taskDelay;
    }

    /* renamed from: component4, reason: from getter */
    public final long getTaskPeriod() {
        return this.taskPeriod;
    }

    /* renamed from: component5, reason: from getter */
    public final int getTaskRepeat() {
        return this.taskRepeat;
    }

    /* renamed from: component6, reason: from getter */
    public final ExecutionType getTaskExecutionType() {
        return this.taskExecutionType;
    }

    /* renamed from: component7, reason: from getter */
    public final boolean getTaskBindWithGLContext() {
        return this.taskBindWithGLContext;
    }

    /* renamed from: component8, reason: from getter */
    public final boolean getTaskMainContext() {
        return this.taskMainContext;
    }

    public final TaskOptions copy(String taskName, int taskPriority, long taskDelay, long taskPeriod, int taskRepeat, ExecutionType taskExecutionType, boolean taskBindWithGLContext, boolean taskMainContext) {
        Intrinsics.checkNotNullParameter(taskName, "taskName");
        Intrinsics.checkNotNullParameter(taskExecutionType, "taskExecutionType");
        return new TaskOptions(taskName, taskPriority, taskDelay, taskPeriod, taskRepeat, taskExecutionType, taskBindWithGLContext, taskMainContext);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TaskOptions)) {
            return false;
        }
        TaskOptions taskOptions = (TaskOptions) other;
        return Intrinsics.areEqual(this.taskName, taskOptions.taskName) && this.taskPriority == taskOptions.taskPriority && this.taskDelay == taskOptions.taskDelay && this.taskPeriod == taskOptions.taskPeriod && this.taskRepeat == taskOptions.taskRepeat && this.taskExecutionType == taskOptions.taskExecutionType && this.taskBindWithGLContext == taskOptions.taskBindWithGLContext && this.taskMainContext == taskOptions.taskMainContext;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public int hashCode() {
        int hashCode = ((((((((((this.taskName.hashCode() * 31) + Integer.hashCode(this.taskPriority)) * 31) + Long.hashCode(this.taskDelay)) * 31) + Long.hashCode(this.taskPeriod)) * 31) + Integer.hashCode(this.taskRepeat)) * 31) + this.taskExecutionType.hashCode()) * 31;
        boolean z = this.taskBindWithGLContext;
        int i = z ? 1 : 0;
        int i2 = (hashCode + i) * 31;
        boolean z2 = this.taskMainContext;
        return i2 + (z2 ? 1 : z2 ? 1 : 0);
    }

    public String toString() {
        return "TaskOptions(taskName=" + this.taskName + ", taskPriority=" + this.taskPriority + ", taskDelay=" + this.taskDelay + ", taskPeriod=" + this.taskPeriod + ", taskRepeat=" + this.taskRepeat + ", taskExecutionType=" + this.taskExecutionType + ", taskBindWithGLContext=" + this.taskBindWithGLContext + ", taskMainContext=" + this.taskMainContext + ")";
    }

    public TaskOptions(String taskName, int i, long j, long j2, int i2, ExecutionType taskExecutionType, boolean z, boolean z2) {
        Intrinsics.checkNotNullParameter(taskName, "taskName");
        Intrinsics.checkNotNullParameter(taskExecutionType, "taskExecutionType");
        this.taskName = taskName;
        this.taskPriority = i;
        this.taskDelay = j;
        this.taskPeriod = j2;
        this.taskRepeat = i2;
        this.taskExecutionType = taskExecutionType;
        this.taskBindWithGLContext = z;
        this.taskMainContext = z2;
    }

    public /* synthetic */ TaskOptions(String str, int i, long j, long j2, int i2, ExecutionType executionType, boolean z, boolean z2, int i3, DefaultConstructorMarker defaultConstructorMarker) {
        this((i3 & 1) != 0 ? "" : str,
             (i3 & 2) != 0 ? 0 : i,
             (i3 & 4) != 0 ? 0L : j,
             (i3 & 8) != 0 ? 0L : j2,
             (i3 & 16) != 0 ? 0 : i2,
             (i3 & 32) != 0 ? ExecutionType.Deferred : executionType,
             (i3 & 64) != 0 ? false : z,
             (i3 & 128) != 0 ? false : z2);
    }
}
