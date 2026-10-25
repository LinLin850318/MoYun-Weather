package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.heytap.voiceassistant.sdk.tts.constant.SpeechConstant;
import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class VideoEntity extends ViewEntity {
    public static final String INVISIBLE_AUTO_PAUSE = "invisible_auto_pause";
    public static final String PLAY_SPEED = "playSpeed";
    public static final String REPEAT_MODE = "repeatMode";
    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_ONE = 1;
    public static final int RESIZE_FILL = 3;
    public static final int RESIZE_FIXED_HEIGHT = 2;
    public static final int RESIZE_FIXED_WIDTH = 1;
    public static final String RESIZE_MODE = "resizeMode";
    public static final int RESIZE_MODE_FIT = 0;
    public static final int RESIZE_ZOOM = 4;
    public static final String STATE_LISTENER = "stateListener";
    public static final String VISIBLE_AUTO_PLAY = "visible_auto_play";
    public static final String VOLUME_VALUE = "volumeValue";

    public VideoEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "video");
    }

    public final void setSrc(int rawId) {
        OJson.put(getMJSONObject(), ParserTag.TAG_SRC, rawId);
    }

    public final void setSrc(String src) {
        Intrinsics.checkNotNullParameter(src, "src");
        OJson.put(getMJSONObject(), ParserTag.TAG_SRC, src);
    }

    public final void setResizeMode(int resizeMode) {
        OJson.put(getMJSONObject(), RESIZE_MODE, resizeMode);
    }

    public final void setRepeatMode(int repeatMode) {
        OJson.put(getMJSONObject(), "repeatMode", repeatMode);
    }

    public final void setVolume(float volume) {
        OJson.put(getMJSONObject(), VOLUME_VALUE, Float.valueOf(volume));
    }

    public final void setSpeed(float speed) {
        OJson.put(getMJSONObject(), PLAY_SPEED, Float.valueOf(speed));
    }

    public final void setVisibleAutoPlay(boolean value) {
        OJson.put(getMJSONObject(), VISIBLE_AUTO_PLAY, value);
    }

    public final void setInVisibleAutoPause(boolean value) {
        OJson.put(getMJSONObject(), INVISIBLE_AUTO_PAUSE, value);
    }
}
