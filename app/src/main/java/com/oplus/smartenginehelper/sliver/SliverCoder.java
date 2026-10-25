package com.oplus.smartenginehelper.sliver;

import com.oplus.smartenginehelper.OJson;

import com.heytap.voiceassistant.sdk.tts.constant.SpeechConstant;
import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import com.oplus.smartenginehelper.entity.TextEntity;
import com.oplus.smartenginehelper.entity.VideoEntity;
import java.nio.charset.Charset;
import java.util.Map;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class SliverCoder {
    private final JSONArray jsonArray;

    public SliverCoder(byte[] byteArray) {
        Intrinsics.checkNotNullParameter(byteArray, "byteArray");
        this.jsonArray = OJson.arr(new String(byteArray, Charsets.UTF_8));
    }

    public final void setTextViewText(String id, String value) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(value, "value");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "text", value);
    }

    public final void setTextViewTextSize(String id, int value) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_TEXT_SIZE, Integer.valueOf(value));
    }

    public final void setTextViewCompoundDrawables(String id, String start, String top, String end, String bottom) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(start, "start");
        Intrinsics.checkNotNullParameter(top, "top");
        Intrinsics.checkNotNullParameter(end, "end");
        Intrinsics.checkNotNullParameter(bottom, "bottom");
        SliverUtils sliverUtils = SliverUtils.INSTANCE;
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_START, start);
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_TOP, top);
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_END, end);
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_BOTTOM, bottom);
    }

    public final void setTextViewCompoundDrawables(String id, int start, int top, int end, int bottom) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils sliverUtils = SliverUtils.INSTANCE;
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_START, Integer.valueOf(start));
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_TOP, Integer.valueOf(top));
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_END, Integer.valueOf(end));
        sliverUtils.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_DRAWABLE_BOTTOM, Integer.valueOf(bottom));
    }

    public final void setImageViewResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_SRC, src);
    }

    public final void setImageViewResource(String id, int src) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_SRC, Integer.valueOf(src));
    }

    public final void setViewVisibility(String id, int value) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "visibility", Integer.valueOf(value));
    }

    public final void setTextColor(String id, int color) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_TEXT_COLOR, Integer.valueOf(color));
    }

    public final void setTextColor(String id, String color) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(color, "color");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_TEXT_COLOR, color);
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ void setClickToActivity$default(SliverCoder sliverCoder, String str, String str2, String str3, String str4, Map map, int i, Object obj) {
        if ((i & 8) != 0) {
            str4 = null;
        }
        if ((i & 16) != 0) {
            map = null;
        }
        sliverCoder.setClickToActivity(str, str2, str3, str4, map);
    }

    public final void setClickToActivity(String id, String packageName, String action, String category, Map<String, String> params) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(packageName, "packageName");
        Intrinsics.checkNotNullParameter(action, "action");
        JSONObject jSONObject = new JSONObject();
        OJson.put(jSONObject, "type", ParserTag.TAG_ACTIVITY);
        OJson.put(jSONObject, ParserTag.TAG_PACKAGE_NAME, packageName);
        OJson.put(jSONObject, "action", action);
        if (category != null && category.length() != 0) {
            OJson.put(jSONObject, ParserTag.TAG_CATEGORY, category);
        }
        if (params != null && !params.isEmpty()) {
            OJson.put(jSONObject, "params", OJson.obj(params));
        }
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_ONCLICK, jSONObject);
    }

    public final void setVideoViewResource(String id, int src) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_SRC, Integer.valueOf(src));
    }

    public final void setVideoViewResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_SRC, src);
    }

    public final void setBackground(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "background", src);
    }

    public final void setImageScaleType(String id, String scaleType) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(scaleType, "scaleType");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.TAG_SCALE_TYPE, scaleType);
    }

    public final void setLottieResource(String id, String src) {
        Intrinsics.checkNotNullParameter(id, "id");
        Intrinsics.checkNotNullParameter(src, "src");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.ASSET_NAME, src);
    }

    public final void setLottieResource(String id, int rawId) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, ParserTag.ASSET_NAME, Integer.valueOf(rawId));
    }

    public final void setRoundImageRadius(String id, int radius) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "borderRadius", Integer.valueOf(radius));
    }

    public final void setRoundImageType(String id, int type) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "imageType", Integer.valueOf(type));
    }

    public final void setLayoutWidth(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_width", Integer.valueOf(size));
    }

    public final void setLayoutHeight(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_height", Integer.valueOf(size));
    }

    public final void setPaddingStart(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "paddingStart", Integer.valueOf(size));
    }

    public final void setPaddingEnd(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "paddingEnd", Integer.valueOf(size));
    }

    public final void setPaddingTop(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "paddingTop", Integer.valueOf(size));
    }

    public final void setPaddingBottom(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "paddingBottom", Integer.valueOf(size));
    }

    public final void setMarginStart(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_marginStart", Integer.valueOf(size));
    }

    public final void setMarginEnd(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_marginEnd", Integer.valueOf(size));
    }

    public final void setMarginTop(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_marginTop", Integer.valueOf(size));
    }

    public final void setMarginBottom(String id, int size) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "layout_marginBottom", Integer.valueOf(size));
    }

    public final void setVisibility(String id, int visibility) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, "visibility", Integer.valueOf(visibility));
    }

    public final void setVideoVolume(String id, float volume) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, VideoEntity.VOLUME_VALUE, Float.valueOf(volume));
    }

    public final void setVideoSpeed(String id, float speed) {
        Intrinsics.checkNotNullParameter(id, "id");
        SliverUtils.INSTANCE.tryReplaceOrAdd(this.jsonArray, id, VideoEntity.PLAY_SPEED, Float.valueOf(speed));
    }

    public final byte[] build() {
        String jSONArray = this.jsonArray.toString();
        Intrinsics.checkNotNullExpressionValue(jSONArray, "jsonArray.toString()");
        Charset charset = Charsets.UTF_8;
        if (jSONArray == null) {
            throw new NullPointerException("null cannot be cast to non-null type java.lang.String");
        }
        byte[] bytes = jSONArray.getBytes(charset);
        Intrinsics.checkNotNullExpressionValue(bytes, "(this as java.lang.String).getBytes(charset)");
        return bytes;
    }
}
