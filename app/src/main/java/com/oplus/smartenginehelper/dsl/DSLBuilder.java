package com.oplus.smartenginehelper.dsl;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.AnimEntity;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import com.oplus.smartenginehelper.entity.ClickEntity;
import com.oplus.smartenginehelper.entity.ContentProviderClickEntity;
import com.oplus.smartenginehelper.entity.DrawableEntity;
import com.oplus.smartenginehelper.entity.StartActivityClickEntity;
import com.oplus.smartenginehelper.entity.StartAnimClickEntity;
import com.oplus.smartenginehelper.entity.StartServiceClickEntity;
import com.oplus.smartenginehelper.entity.ViewEntity;
import java.nio.charset.Charset;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
/* loaded from: classes4.dex */
public final class DSLBuilder {
    private JSONArray mChildJSONArray;
    private final JSONObject mJSONObject;

    public DSLBuilder(String str) {
        this.mJSONObject = new JSONObject();
        OJson.put(this.mJSONObject, "type", ParserTag.TYPE_CONSTRAINT);
        if (str != null) {
            OJson.put(this.mJSONObject, "package", str);
        }
    }

    public final void setRootLayoutWidth(String layoutWidth) {
        Intrinsics.checkNotNullParameter(layoutWidth, "layoutWidth");
        OJson.put(this.mJSONObject, "layout_width", layoutWidth);
    }

    public final void setRootLayoutWidth(int layoutWidth) {
        String str;
        if (layoutWidth == -2) {
            str = ViewEntity.WRAP_CONTENT;
        } else if (layoutWidth == -1) {
            str = ViewEntity.MATCH_PARENT;
        } else {
            str = String.valueOf(layoutWidth);
        }
        OJson.put(this.mJSONObject, "layout_width", str);
    }

    public final void setRootLayoutHeight(String layoutHeight) {
        Intrinsics.checkNotNullParameter(layoutHeight, "layoutHeight");
        OJson.put(this.mJSONObject, "layout_height", layoutHeight);
    }

    public final void setRootLayoutHeight(int layoutHeight) {
        String str;
        if (layoutHeight == -2) {
            str = ViewEntity.WRAP_CONTENT;
        } else if (layoutHeight == -1) {
            str = ViewEntity.MATCH_PARENT;
        } else {
            str = String.valueOf(layoutHeight);
        }
        OJson.put(this.mJSONObject, "layout_height", str);
    }

    public final void setRootId(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, "id", id);
    }

    public final void setRootAutoAnim(boolean autoAnim) {
        OJson.put(this.mJSONObject, ParserTag.TAG_AUTO_ANIM, autoAnim);
    }

    public final void setRootBackground(String background) {
        Intrinsics.checkNotNullParameter(background, "background");
        OJson.put(this.mJSONObject, "background", background);
    }

    public final void setRootBackground(DrawableEntity drawableEntity) {
        Intrinsics.checkNotNullParameter(drawableEntity, "drawableEntity");
        OJson.put(this.mJSONObject, "background", drawableEntity.getMJSONObject());
    }

    public final void setRootBackgroundResource(int resId) {
        OJson.put(this.mJSONObject, "background", resId);
    }

    public final void setRootStateListAnimator(String stateListAnimator) {
        Intrinsics.checkNotNullParameter(stateListAnimator, "stateListAnimator");
        OJson.put(this.mJSONObject, "stateListAnimator", stateListAnimator);
    }

    public final void setRootStateListAnimatorResource(int resId) {
        OJson.put(this.mJSONObject, "stateListAnimator", resId);
    }

    public final void setRootAlpha(float alpha) {
        OJson.put(this.mJSONObject, "alpha", Float.valueOf(alpha));
    }

    public final void setRootEnabled(boolean enabled) {
        OJson.put(this.mJSONObject, ViewEntity.ENABLED, enabled);
    }

    public final void setRootClickable(boolean clickable) {
        OJson.put(this.mJSONObject, ViewEntity.CLICKABLE, clickable);
    }

    public final void setRootVisibility(String visibility) {
        Intrinsics.checkNotNullParameter(visibility, "visibility");
        OJson.put(this.mJSONObject, "visibility", visibility);
    }

    public final void setRootVisibility(int visibility) {
        OJson.put(this.mJSONObject, "visibility", visibility);
    }

    public final void setRootContentDescription(String contentDescription) {
        Intrinsics.checkNotNullParameter(contentDescription, "contentDescription");
        OJson.put(this.mJSONObject, ViewEntity.CONTENT_DESCRIPTION, contentDescription);
    }

    public final void setRootMinWidth(int minWidth) {
        OJson.put(this.mJSONObject, ViewEntity.MIN_WIDTH, minWidth);
    }

    public final void setRootMinHeight(int minHeight) {
        OJson.put(this.mJSONObject, ViewEntity.MIN_HEIGHT, minHeight);
    }

    public final void setRootElevation(float elevation) {
        OJson.put(this.mJSONObject, ViewEntity.ELEVATION, Float.valueOf(elevation));
    }

    public final void setRootForceDarkAllowed(boolean forceDarkAllowed) {
        OJson.put(this.mJSONObject, ViewEntity.FORCE_DARK_ALLOWED, forceDarkAllowed);
    }

    public final void setRootPaddingTop(int paddingTop) {
        OJson.put(this.mJSONObject, "paddingTop", paddingTop);
    }

    public final void setRootPaddingStart(int paddingStart) {
        OJson.put(this.mJSONObject, "paddingStart", paddingStart);
    }

    public final void setRootPaddingBottom(int paddingBottom) {
        OJson.put(this.mJSONObject, "paddingBottom", paddingBottom);
    }

    public final void setRootPaddingEnd(int paddingEnd) {
        OJson.put(this.mJSONObject, "paddingEnd", paddingEnd);
    }

    public final void setRootMarginTop(int marginTop) {
        OJson.put(this.mJSONObject, "layout_marginTop", marginTop);
    }

    public final void setRootMarginStart(int marginStart) {
        OJson.put(this.mJSONObject, "layout_marginStart", marginStart);
    }

    public final void setRootMarginBottom(int marginBottom) {
        OJson.put(this.mJSONObject, "layout_marginBottom", marginBottom);
    }

    public final void setRootMarginEnd(int marginEnd) {
        OJson.put(this.mJSONObject, "layout_marginEnd", marginEnd);
    }

    public final void seRootAnim(AnimEntity animEntity) {
        Intrinsics.checkNotNullParameter(animEntity, "animEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ANIM, animEntity.getMJSONObject());
    }

    public final void setRootSliverAnim(AnimEntity sliverAnimEntity) {
        Intrinsics.checkNotNullParameter(sliverAnimEntity, "sliverAnimEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_SLIVER_ANIM, sliverAnimEntity.getMJSONObject());
    }

    public final void setRootOnClick(ClickEntity... clickEntities) {
        Intrinsics.checkNotNullParameter(clickEntities, "clickEntities");
        JSONArray jSONArray = new JSONArray();
        for (ClickEntity clickEntity : clickEntities) {
            OJson.put(jSONArray, clickEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, jSONArray);
    }

    public final void setRootOnClickStartActivity(StartActivityClickEntity startActivityClickEntity) {
        Intrinsics.checkNotNullParameter(startActivityClickEntity, "startActivityClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startActivityClickEntity.getMJSONObject());
    }

    public final void setRootOnClickStartService(StartServiceClickEntity startServiceClickEntity) {
        Intrinsics.checkNotNullParameter(startServiceClickEntity, "startServiceClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startServiceClickEntity.getMJSONObject());
    }

    public final void setRootOnClickStartAnim(StartAnimClickEntity startAnimClickEntity) {
        Intrinsics.checkNotNullParameter(startAnimClickEntity, "startAnimClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startAnimClickEntity.getMJSONObject());
    }

    public final void setRootOnClickStartContentProvider(ContentProviderClickEntity contentProviderClickEntity) {
        Intrinsics.checkNotNullParameter(contentProviderClickEntity, "contentProviderClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, contentProviderClickEntity.getMJSONObject());
    }

    public final void setRootOnClickApi(ClickApiEntity clickApiEntity) {
        Intrinsics.checkNotNullParameter(clickApiEntity, "clickApiEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, clickApiEntity.getMJSONObject());
    }

    public final void addView(ViewEntity viewEntity) {
        Intrinsics.checkNotNullParameter(viewEntity, "viewEntity");
        if (this.mChildJSONArray == null) {
            JSONArray jSONArray = new JSONArray();
            this.mChildJSONArray = jSONArray;
            OJson.put(this.mJSONObject, ParserTag.TAG_CHILD, jSONArray);
        }
        JSONArray jSONArray2 = this.mChildJSONArray;
        if (jSONArray2 != null) {
            OJson.put(jSONArray2, viewEntity.getMJSONObject());
        }
    }

    public final byte[] build() {
        String jSONObject = this.mJSONObject.toString();
        Intrinsics.checkNotNullExpressionValue(jSONObject, "mJSONObject.toString()");
        Charset charset = Charsets.UTF_8;
        if (jSONObject == null) {
            throw new NullPointerException("null cannot be cast to non-null type java.lang.String");
        }
        byte[] bytes = jSONObject.getBytes(charset);
        Intrinsics.checkNotNullExpressionValue(bytes, "(this as java.lang.String).getBytes(charset)");
        return bytes;
    }
}
