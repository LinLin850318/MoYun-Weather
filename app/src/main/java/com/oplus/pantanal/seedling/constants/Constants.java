package com.oplus.pantanal.seedling.constants;

import android.net.Uri;
import com.oplus.pantanal.seedling.intent.IntentManager;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import kotlin.Metadata;
import kotlin.annotation.AnnotationRetention;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes.dex */
public final class Constants {
    public static final String ASSISTANT_PERMISSION = "com.oplus.permission.safe.ASSISTANT";
    public static final String ASSISTANT_SCREEN_CARD_SERVICE_AUTHORITY = "com.oplus.cardservice.repository.provider.CardServiceServerProvider";
    public static final Constants INSTANCE = new Constants();
    public static final String INTENT_PROVIDER_AUTHORITY = "com.oplus.pantanal.ums.IntentProvider";
    private static final Uri INTENT_PROVIDER_URI;
    public static final String IS_SUPPORT_MULTI_INSTANCE = "isSupportMultiInstance";
    public static final String KEY_CODE = "code";
    public static final String KEY_FLUID_CLOUD_RESULT = "fluidCloudResult";
    public static final String KEY_FLUID_CLOUD_SUPPORT = "is_fluid_cloud_support";
    public static final String KEY_IS_SERVICE_SUPPORT_MULTI_INSTANCE = "isServiceSupportMultiInstance";
    public static final String KEY_IS_SUPPORT_MULTI_INSTANCE = "isUmsSupportMultiInstance";
    public static final String KEY_IS_SUPPORT_SERVICE_IDS = "key_service_ids";
    public static final String KEY_LEGACY_INTENT_DATA = "LegacyIntentData";
    public static final String KEY_MESSAGE = "message";
    public static final String KEY_QUERYTYPE = "queryType";
    public static final String KEY_QUERY_FLUID_CLOUD_METHOD = "queryFluidCloud";
    public static final String KEY_RESULT = "result";
    public static final String KEY_SEEDLING_CARD_SUPPORT = "is_seedling_support";
    public static final String KEY_SEEDLING_INTENT_SUPPORT = "is_system_send_intent_support";
    public static final String KEY_SERVICE_ID = "serviceId";
    public static final String KEY_SERVICE_IDS = "serviceIds";
    public static final String KEY_SERVICE_INSTANCE_ID = "service_instance_id";
    public static final String KEY_SERVICE_SWITCH = "serviceSwitch";
    public static final String META_DATA_ABNORMAL_MODE_SUPPORT = "abnormalModeSupport";
    public static final String META_DATA_CARD_SERVICE_SUPPORT = "isCardServiceSupport";
    public static final String META_DATA_IS_SEEDLING_CARD_SUPPORT = "isSeedlingCardSupport";
    public static final String META_DATA_IS_SEEDLING_INTENT_SUPPORT = "isSeedlingIntentSupport";
    public static final String META_DATA_SCENE_SUPPORT_LEGACY_INTENT_DATA = "SupportLegacyIntentData";
    public static final String METHOD_FLUID_CLOUD_SUPPORT = "isFluidCloudSupport";
    public static final String METHOD_SEEDLING_SUPPORT = "isSeedlingSupport";
    public static final String METHOD_SHARE_LEGACY_INTENT_DATA = "shareLegacyIntentData";
    public static final String METHOD_SYSTEM_INTENT_SUPPORT = "isSystemSendIntentSupport";
    public static final String NODE_NAME = "SEEDLING_SUPPORT_SDK";
    public static final String PACKAGE_NAME_ASSISTANT_SCREEN = "com.coloros.assistantscreen";
    public static final String PACKAGE_NAME_HEALTH_EXPORT = "com.heytap.health.international";
    public static final String PACKAGE_NAME_LINK_DOMESTIC = "com.realme.linkcn";
    public static final String PACKAGE_NAME_LINK_EXPORT = "com.realme.link";
    public static final String PKG_NAME_ASSISTANT_SCREEN = "com.coloros.assistantscreen";
    public static final String PKG_NAME_FULL_SEARCH = "com.heytap.quicksearchbox";
    public static final String PKG_NAME_LAUNCHER = "com.android.systemui";
    public static final String PKG_NAME_SEEDLING_HOST_APP = "com.oplus.seedling.hostapp";
    public static final String PKG_NAME_SYSTEM_UI = "com.android.systemui";
    public static final String PROVIDER_AUTHORITY_AI_FLOW = " com.oplus.card.ums.server.aiflow.provider";
    public static final String PROVIDER_AUTHORITY_ASSISTANT_SCREEN = "com.oplus.card.server.provider";
    public static final String PROVIDER_AUTHORITY_FULL_SEARCH = "com.oplus.card.server.full.search.provider";
    public static final String PROVIDER_AUTHORITY_LAUNCHER = "com.oplus.card.server.launcher.provider";
    public static final String PROVIDER_AUTHORITY_SECONDARY_HOME = "com.oplus.card.server.secondaryhome.provider";
    public static final String PROVIDER_AUTHORITY_SEEDLING_HOST_APP = "com.oplus.card.server.seedlinghost.provider";
    public static final String PROVIDER_AUTHORITY_SYSTEM_UI = "com.oplus.card.server.systemui.provider";
    public static final String SCENE_LEGACY_INTENT_PROVIDER_AUTHORITY = "com.oplus.sceneservice.LegacyIntentProvider";
    public static final String SCENE_SERVICE_PACKAGE_NAME = "com.coloros.sceneservice";
    public static final String SUPPORT_SUPER_CHANNEL = "supportSuperChannel";
    private static final Uri SWITCH_QUERY_URI;
    public static final String TAG = "SEEDLING_SUPPORT_SDK(4000011)";
    public static final String UMS_CARD_SERVICE_AUTHORITY = "com.oplus.pantanal.ums.cardservice.provider.CardServiceServerProvider";
    public static final String UMS_PACKAGE_NAME = "com.oplus.pantanal.ums";
    private static final Uri UMS_QUERY_ADVICE_URI;

    private Constants() {
    }

    static {
        Uri parse = Uri.parse(IntentManager.START_INTENTS);
        Intrinsics.checkNotNullExpressionValue(parse, "parse(...)");
        INTENT_PROVIDER_URI = parse;
        SWITCH_QUERY_URI = Uri.parse("content://intelligent_data_expositor/switch");
        UMS_QUERY_ADVICE_URI = Uri.parse("content://com.oplus.pantanal.ums.statictis");
    }

    public final Uri getINTENT_PROVIDER_URI() {
        return INTENT_PROVIDER_URI;
    }

    public final Uri getSWITCH_QUERY_URI() {
        return SWITCH_QUERY_URI;
    }

    public final Uri getUMS_QUERY_ADVICE_URI() {
        return UMS_QUERY_ADVICE_URI;
    }
    @Retention(RetentionPolicy.SOURCE)
    @kotlin.annotation.Retention(AnnotationRetention.SOURCE)
    /* loaded from: classes4.dex */
    public @interface FluidCloudSize {

        /* renamed from: Companion, reason: from kotlin metadata */
        public static final Companion INSTANCE = Companion.$$INSTANCE;
        public static final int NOTIFICATION_LG = 9;
        public static final int NOTIFICATION_MD = 8;
        public static final int NOTIFICATION_SM = 7;
        public static final int UNKNOWN = -1;
        /* loaded from: classes4.dex */
        public static final class Companion {
            static final /* synthetic */ Companion $$INSTANCE = new Companion();
            public static final int NOTIFICATION_LG = 9;
            public static final int NOTIFICATION_MD = 8;
            public static final int NOTIFICATION_SM = 7;
            public static final int UNKNOWN = -1;

            private Companion() {
            }
        }
    }
}
