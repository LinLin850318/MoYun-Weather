package com.oplus.pantanal.seedling.constants;

import kotlin.Metadata;
/* loaded from: classes4.dex */
public final class TraceConstants {
    public static final int ERROR_CODE_INTENT_RESULT_ERROR = 9200004;
    public static final int ERROR_CODE_NOT_SUPPORT_SYSTEM_INTENT = 9200002;
    public static final int ERROR_CODE_TO_UMS_ERROR = 9200003;
    public static final int ERROR_CODE_UPDATE_DATA_CHANNEL = 9200061;
    public static final int ERROR_CODE_UPDATE_DATA_NOT_INIT = 9200064;
    public static final int ERROR_CODE_UPDATE_DATA_PARAMS_ERROR = 9200063;
    public static final int ERROR_CODE_UPDATE_DATA_PROCESS_DATA = 9200062;
    public static final int ERROR_CODE_UPDATE_INTELLIGENT_DATA = 9200111;
    public static final int ERROR_CODE_USER_IS_LOCKED = 9200001;
    public static final TraceConstants INSTANCE = new TraceConstants();
    public static final String INTELLIGENT_DATA_EVENT = "event";
    public static final String INTELLIGENT_DATA_EVENT_CODE = "eventCode";
    public static final String KEY_ACTION = "intent";
    public static final String KEY_APP_VERSION_NAME = "appVersionName";
    public static final String KEY_NEW_TRACE_CONTEXT = "new_utracecontext";
    public static final String KEY_OLD_TRACE_CONTEXT = "utracecontext";
    public static final String KEY_PKG_NAME = "pkgName";
    public static final String KEY_SECOND_TERM_TRACE_CONTEXT = "SecondTermTraceContext";
    public static final String KEY_TRACE_CONTEXT = "intent_trace_context";
    public static final String NODE_CARD_OBSERVE = "920002";
    public static final String NODE_CARD_ON_CREATE = "920004";
    public static final String NODE_CARD_ON_SHOW = "920010";
    public static final String NODE_CARD_ON_SUBSCRIBED = "920003";
    public static final String NODE_CARD_ON_UNSUBSCRIBED = "920008";
    public static final String NODE_CARD_ON_UPDATE_DATA = "920005";
    public static final String NODE_INTENT_RESULT = "920001";
    public static final String NODE_SEND_SEEDLING = "920000";
    public static final String NODE_UPDATE_ALL_CARD_DATA = "920007";
    public static final String NODE_UPDATE_DATA = "920006";
    public static final String NODE_UPDATE_INTELLIGENT_DATA = "920011";
    public static final String SDK_VERSION_NAME = "seedling_support_ver";
    public static final String SERVICE_ID = "serviceId";

    private TraceConstants() {
    }
}
