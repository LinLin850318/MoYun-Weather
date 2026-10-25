package com.oplus.channel.client.data;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Map;
import kotlin.Metadata;
import kotlin.TuplesKt;
import kotlin.annotation.AnnotationRetention;
import kotlin.collections.MapsKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final /* data */ class Action {
    public static final String CLICK_ID_KEY = "click_id";
    public static final String CONFIGURATION_LIST_KEY = "configuration_list_key";
    public static final String EXPOSED_STATE_KEY = "exposed_state";
    public static final String EXPOSED_STATE_VALUE_EXPOSED = "exposed";
    public static final String EXPOSED_STATE_VALUE_HIDDEN = "hidden";
    public static final String LIFE_CIRCLE_KEY = "life_circle";
    public static final String LIFE_CIRCLE_VALUE_CREATE = "create";
    public static final String LIFE_CIRCLE_VALUE_DESTROY = "destroy";
    public static final String LIFE_CIRCLE_VALUE_PAUSE = "pause";
    public static final String LIFE_CIRCLE_VALUE_RESUME = "resume";
    public static final String LIFE_CIRCLE_VALUE_START = "start";
    public static final String PUBLISH_CONFIGURATION_LIST = "publish_configuration_list";
    private final int action;
    private final Map<String, String> extraParams;
    private final boolean shouldForceFetch;

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    private static final Action ACTION_CREATE = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", "create")), 1, null);
    private static final Action ACTION_DESTROY = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", "destroy")), 1, null);
    private static final Action ACTION_START = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", "create")), 1, null);
    public static final String LIFE_CIRCLE_VALUE_STOP = "stop";
    private static final Action ACTION_STOP = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", LIFE_CIRCLE_VALUE_STOP)), 1, null);
    private static final Action ACTION_RESUME = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", "resume")), 1, null);
    private static final Action ACTION_PAUSE = new Action(false, 2, MapsKt.mapOf(TuplesKt.to("life_circle", "pause")), 1, null);

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ Action copy$default(Action action, boolean z, int i, Map map, int i2, Object obj) {
        if ((i2 & 1) != 0) {
            z = action.shouldForceFetch;
        }
        if ((i2 & 2) != 0) {
            i = action.action;
        }
        if ((i2 & 4) != 0) {
            map = action.extraParams;
        }
        return action.copy(z, i, map);
    }

    /* renamed from: component1, reason: from getter */
    public final boolean getShouldForceFetch() {
        return this.shouldForceFetch;
    }

    /* renamed from: component2, reason: from getter */
    public final int getAction() {
        return this.action;
    }

    public final Map<String, String> component3() {
        return this.extraParams;
    }

    public final Action copy(boolean shouldForceFetch, int action, Map<String, String> extraParams) {
        Intrinsics.checkNotNullParameter(extraParams, "extraParams");
        return new Action(shouldForceFetch, action, extraParams);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Action)) {
            return false;
        }
        Action action = (Action) other;
        return this.shouldForceFetch == action.shouldForceFetch && this.action == action.action && Intrinsics.areEqual(this.extraParams, action.extraParams);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v1, types: [int] */
    /* JADX WARN: Type inference failed for: r0v6 */
    /* JADX WARN: Type inference failed for: r0v7 */
    public int hashCode() {
        int r0 = this.shouldForceFetch ? 1 : 0;
        return (((r0 * 31) + Integer.hashCode(this.action)) * 31) + this.extraParams.hashCode();
    }

    public String toString() {
        return "Action(shouldForceFetch=" + this.shouldForceFetch + ", action=" + this.action + ", extraParams=" + this.extraParams + ')';
    }

    public Action(boolean z, int i, Map<String, String> extraParams) {
        Intrinsics.checkNotNullParameter(extraParams, "extraParams");
        this.shouldForceFetch = z;
        this.action = i;
        this.extraParams = extraParams;
    }

    public /* synthetic */ Action(boolean z, int i, Map map, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this((i2 & 1) != 0 ? false : z, i, map);
    }



    public final Map<String, String> getExtraParams() {
        return this.extraParams;
    }
    @Retention(RetentionPolicy.SOURCE)
    @kotlin.annotation.Retention(AnnotationRetention.SOURCE)
    /* loaded from: classes4.dex */
    public @interface ACTION {
        public static final int CLICK = 1;
        public static final int CONFIGURATION_LIST = 5;

        /* renamed from: Companion, reason: from kotlin metadata */
        public static final Companion INSTANCE = Companion.$$INSTANCE;
        public static final int EXPOSED_STATE = 3;
        public static final int INVALIDATE = 4;
        public static final int LIFE_CIRCLE = 2;
        /* loaded from: classes4.dex */
        public static final class Companion {
            static final /* synthetic */ Companion $$INSTANCE = new Companion();
            public static final int CLICK = 1;
            public static final int CONFIGURATION_LIST = 5;
            public static final int EXPOSED_STATE = 3;
            public static final int INVALIDATE = 4;
            public static final int LIFE_CIRCLE = 2;

            private Companion() {
            }
        }
    }
    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final Action getACTION_CREATE() {
            return Action.ACTION_CREATE;
        }

        public final Action getACTION_DESTROY() {
            return Action.ACTION_DESTROY;
        }

        public final Action getACTION_START() {
            return Action.ACTION_START;
        }

        public final Action getACTION_STOP() {
            return Action.ACTION_STOP;
        }

        public final Action getACTION_RESUME() {
            return Action.ACTION_RESUME;
        }

        public final Action getACTION_PAUSE() {
            return Action.ACTION_PAUSE;
        }
    }
}
