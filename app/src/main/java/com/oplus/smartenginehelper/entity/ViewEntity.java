package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public abstract class ViewEntity {
    public static final String ALPHA = "alpha";
    public static final String BACKGROUND = "background";
    public static final String CLICKABLE = "clickable";
    public static final String CONTENT_DESCRIPTION = "contentDescription";
    public static final String ELEVATION = "elevation";
    public static final String ENABLED = "enabled";
    public static final String FORCE_DARK_ALLOWED = "forceDarkAllowed";
    public static final String HEIGHT = "layout_height";
    public static final String MARGIN_BOTTOM = "layout_marginBottom";
    public static final String MARGIN_END = "layout_marginEnd";
    public static final String MARGIN_START = "layout_marginStart";
    public static final String MARGIN_TOP = "layout_marginTop";
    public static final String MATCH_PARENT = "match_parent";
    public static final String MIN_HEIGHT = "minHeight";
    public static final String MIN_WIDTH = "minWidth";
    public static final String PADDING_BOTTOM = "paddingBottom";
    public static final String PADDING_END = "paddingEnd";
    public static final String PADDING_START = "paddingStart";
    public static final String PADDING_TOP = "paddingTop";
    public static final String ROTATION = "rotation";
    public static final String ROTATION_X = "rotationX";
    public static final String ROTATION_Y = "rotationY";
    public static final String SCALE_X = "scaleX";
    public static final String SCALE_Y = "scaleY";
    public static final String STATE_LIST_ANIMATOR = "stateListAnimator";
    public static final String TRANSFORM_PIVOT_X = "transformPivotX";
    public static final String TRANSFORM_PIVOT_Y = "transformPivotY";
    public static final String TRANSLATION_X = "translationX";
    public static final String TRANSLATION_Y = "translationY";
    public static final String TRANSLATION_Z = "translationZ";
    public static final String VISIBILITY = "visibility";
    public static final String WIDTH = "layout_width";
    public static final String WRAP_CONTENT = "wrap_content";
    private final JSONObject mJSONObject;

    public ViewEntity(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        JSONObject jSONObject = new JSONObject();
        this.mJSONObject = jSONObject;
        OJson.put(jSONObject, "id", id);
    }

    public final JSONObject getMJSONObject() {
        return this.mJSONObject;
    }

    public final void setLayoutWidth(String layoutWidth) {
        Intrinsics.checkNotNullParameter(layoutWidth, "layoutWidth");
        OJson.put(this.mJSONObject, "layout_width", layoutWidth);
    }

    public final void setLayoutWidth(int layoutWidth) {
        String str;
        if (layoutWidth == -2) {
            str = WRAP_CONTENT;
        } else if (layoutWidth == -1) {
            str = MATCH_PARENT;
        } else {
            str = String.valueOf(layoutWidth);
        }
        OJson.put(this.mJSONObject, "layout_width", str);
    }

    public final void setLayoutHeight(String layoutHeight) {
        Intrinsics.checkNotNullParameter(layoutHeight, "layoutHeight");
        OJson.put(this.mJSONObject, "layout_height", layoutHeight);
    }

    public final void setLayoutHeight(int layoutHeight) {
        String str;
        if (layoutHeight == -2) {
            str = WRAP_CONTENT;
        } else if (layoutHeight == -1) {
            str = MATCH_PARENT;
        } else {
            str = String.valueOf(layoutHeight);
        }
        OJson.put(this.mJSONObject, "layout_height", str);
    }

    public final void setBackground(String background) {
        Intrinsics.checkNotNullParameter(background, "background");
        OJson.put(this.mJSONObject, "background", background);
    }

    public final void setBackground(DrawableEntity drawableEntity) {
        Intrinsics.checkNotNullParameter(drawableEntity, "drawableEntity");
        OJson.put(this.mJSONObject, "background", drawableEntity.getMJSONObject());
    }

    public final void setBackgroundResource(int resId) {
        OJson.put(this.mJSONObject, "background", resId);
    }

    public final void setStateListAnimator(String stateListAnimator) {
        Intrinsics.checkNotNullParameter(stateListAnimator, "stateListAnimator");
        OJson.put(this.mJSONObject, "stateListAnimator", stateListAnimator);
    }

    public final void setStateListAnimatorResource(int resId) {
        OJson.put(this.mJSONObject, "stateListAnimator", resId);
    }

    public final void setAlpha(float alpha) {
        OJson.put(this.mJSONObject, "alpha", Float.valueOf(alpha));
    }

    public final void setEnabled(boolean enabled) {
        OJson.put(this.mJSONObject, ENABLED, enabled);
    }

    public final void setClickable(boolean clickable) {
        OJson.put(this.mJSONObject, CLICKABLE, clickable);
    }

    public final void setVisibility(String visibility) {
        Intrinsics.checkNotNullParameter(visibility, "visibility");
        OJson.put(this.mJSONObject, "visibility", visibility);
    }

    public final void setVisibility(int visibility) {
        OJson.put(this.mJSONObject, "visibility", visibility);
    }

    public final void setContentDescription(String contentDescription) {
        Intrinsics.checkNotNullParameter(contentDescription, "contentDescription");
        OJson.put(this.mJSONObject, CONTENT_DESCRIPTION, contentDescription);
    }

    public final void setMinWidth(int minWidth) {
        OJson.put(this.mJSONObject, MIN_WIDTH, minWidth);
    }

    public final void setMinHeight(int minHeight) {
        OJson.put(this.mJSONObject, MIN_HEIGHT, minHeight);
    }

    public final void setElevation(float elevation) {
        OJson.put(this.mJSONObject, ELEVATION, Float.valueOf(elevation));
    }

    public final void setForceDarkAllowed(boolean forceDarkAllowed) {
        OJson.put(this.mJSONObject, FORCE_DARK_ALLOWED, forceDarkAllowed);
    }

    public final void setPaddingTop(int paddingTop) {
        OJson.put(this.mJSONObject, "paddingTop", paddingTop);
    }

    public final void setPaddingStart(int paddingStart) {
        OJson.put(this.mJSONObject, "paddingStart", paddingStart);
    }

    public final void setPaddingBottom(int paddingBottom) {
        OJson.put(this.mJSONObject, "paddingBottom", paddingBottom);
    }

    public final void setPaddingEnd(int paddingEnd) {
        OJson.put(this.mJSONObject, "paddingEnd", paddingEnd);
    }

    public final void setMarginTop(int marginTop) {
        OJson.put(this.mJSONObject, "layout_marginTop", marginTop);
    }

    public final void setMarginStart(int marginStart) {
        OJson.put(this.mJSONObject, "layout_marginStart", marginStart);
    }

    public final void setMarginBottom(int marginBottom) {
        OJson.put(this.mJSONObject, "layout_marginBottom", marginBottom);
    }

    public final void setMarginEnd(int marginEnd) {
        OJson.put(this.mJSONObject, "layout_marginEnd", marginEnd);
    }

    public final void setTranslationX(float translationX) {
        OJson.put(this.mJSONObject, TRANSLATION_X, Float.valueOf(translationX));
    }

    public final void setTranslationY(float translationY) {
        OJson.put(this.mJSONObject, TRANSLATION_Y, Float.valueOf(translationY));
    }

    public final void setTranslationZ(float translationZ) {
        OJson.put(this.mJSONObject, TRANSLATION_Z, Float.valueOf(translationZ));
    }

    public final void setRotation(float rotation) {
        OJson.put(this.mJSONObject, ROTATION, Float.valueOf(rotation));
    }

    public final void setRotationX(float rotationX) {
        OJson.put(this.mJSONObject, ROTATION_X, Float.valueOf(rotationX));
    }

    public final void setRotationY(float rotationY) {
        OJson.put(this.mJSONObject, ROTATION_Y, Float.valueOf(rotationY));
    }

    public final void setPivotX(float pivotX) {
        OJson.put(this.mJSONObject, TRANSFORM_PIVOT_X, Float.valueOf(pivotX));
    }

    public final void setPivotY(float pivotY) {
        OJson.put(this.mJSONObject, TRANSFORM_PIVOT_Y, Float.valueOf(pivotY));
    }

    public final void setScaleX(float scaleX) {
        OJson.put(this.mJSONObject, SCALE_X, Float.valueOf(scaleX));
    }

    public final void setScaleY(float scaleY) {
        OJson.put(this.mJSONObject, SCALE_Y, Float.valueOf(scaleY));
    }

    public final void setLayoutConstraintStartToStartOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.START_TO_START, id);
    }

    public final void setLayoutConstraintStartToEndOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.START_TO_END, id);
    }

    public final void setLayoutConstraintEndToStartOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.END_TO_START, id);
    }

    public final void setLayoutConstraintEndToEndOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.END_TO_END, id);
    }

    public final void setLayoutConstraintTopToTopOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.TOP_TO_TOP, id);
    }

    public final void setLayoutConstraintTopToBottomOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.TOP_TO_BOTTOM, id);
    }

    public final void setLayoutConstraintBottomToTopOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.BOTTOM_TO_TOP, id);
    }

    public final void setLayoutConstraintBottomToBottomOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.BOTTOM_TO_BOTTOM, id);
    }

    public final void setLayoutConstraintHorizontalBias(float horizontalBias) {
        OJson.put(this.mJSONObject, ConstraintEntity.HORIZONTAL_BIAS, Float.valueOf(horizontalBias));
    }

    public final void setLayoutConstraintVerticalBias(float verticalBias) {
        OJson.put(this.mJSONObject, ConstraintEntity.VERTICAL_BIAS, Float.valueOf(verticalBias));
    }

    public final void setLayoutConstraintBaselineToBaselineOf(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.BASELINE_TO_BASELINE, id);
    }

    public final void setLayoutConstraintCircle(String id) {
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(this.mJSONObject, ConstraintEntity.CIRCLE, id);
    }

    public final void setLayoutConstraintCircleRadius(int circleRadius) {
        OJson.put(this.mJSONObject, ConstraintEntity.CIRCLE_RADIUS, circleRadius);
    }

    public final void setLayoutConstraintCircleAngle(float circleAngle) {
        OJson.put(this.mJSONObject, ConstraintEntity.CIRCLE_ANGLE, Float.valueOf(circleAngle));
    }

    public final void setLayoutConstrainedWidth(boolean constrainedWidth) {
        OJson.put(this.mJSONObject, ConstraintEntity.CONSTRAINED_WIDTH, constrainedWidth);
    }

    public final void setLayoutConstrainedHeight(boolean constrainedHeight) {
        OJson.put(this.mJSONObject, ConstraintEntity.CONSTRAINED_HEIGHT, constrainedHeight);
    }

    public final void setLayoutGoneStartMargin(int goneStartMargin) {
        OJson.put(this.mJSONObject, ConstraintEntity.GONE_MARGIN_START, goneStartMargin);
    }

    public final void setLayoutGoneEndMargin(int goneEndMargin) {
        OJson.put(this.mJSONObject, ConstraintEntity.GONE_MARGIN_END, goneEndMargin);
    }

    public final void setLayoutGoneTopMargin(int goneTopMargin) {
        OJson.put(this.mJSONObject, ConstraintEntity.GONE_MARGIN_TOP, goneTopMargin);
    }

    public final void setLayoutGoneBottomMargin(int goneBottomMargin) {
        OJson.put(this.mJSONObject, ConstraintEntity.GONE_MARGIN_BOTTOM, goneBottomMargin);
    }

    public final void setLayoutConstraintWidthDefault(int constraintWidthDefault) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_DEFAULT_WIDTH, constraintWidthDefault);
    }

    public final void setLayoutConstraintHeightDefault(int constraintHeightDefault) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_DEFAULT_HEIGHT, constraintHeightDefault);
    }

    public final void setLayoutConstraintWidthMax(int constraintWidthMax) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_WIDTH_MAX, constraintWidthMax);
    }

    public final void setLayoutConstraintHeightMax(int constraintHeightMax) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_HEIGHT_MAX, constraintHeightMax);
    }

    public final void setLayoutConstraintWidthMin(int constraintWidthMin) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_WIDTH_MIN, constraintWidthMin);
    }

    public final void setLayoutConstraintHeightMin(int constraintHeightMin) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_HEIGHT_MIN, constraintHeightMin);
    }

    public final void setLayoutConstraintWidthPercent(float constraintWidthPercent) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_WIDTH_PERCENT, Float.valueOf(constraintWidthPercent));
    }

    public final void setLayoutConstraintHeightPercent(float constraintHeightPercent) {
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_HEIGHT_PERCENT, Float.valueOf(constraintHeightPercent));
    }

    public final void setLayoutConstraintDimensionRatio(String constraintDimensionRation) {
        Intrinsics.checkNotNullParameter(constraintDimensionRation, "constraintDimensionRation");
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_DIMENSION_RATIO, constraintDimensionRation);
    }

    public final void setLayoutConstraintHorizontalWeight(float constraintHorizontalWeight) {
        OJson.put(this.mJSONObject, ConstraintEntity.CONSTRAINT_HORIZONTAL_WEIGHT, Float.valueOf(constraintHorizontalWeight));
    }

    public final void setLayoutConstraintVerticalWeight(float constraintVerticalWeight) {
        OJson.put(this.mJSONObject, ConstraintEntity.CONSTRAINT_VERTICAL_WEIGHT, Float.valueOf(constraintVerticalWeight));
    }

    public final void setLayoutConstraintHorizontalChainStyle(String constraintHorizontalChainStyle) {
        Intrinsics.checkNotNullParameter(constraintHorizontalChainStyle, "constraintHorizontalChainStyle");
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_HORIZONTAL_CHAIN_STYLE, constraintHorizontalChainStyle);
    }

    public final void setLayoutConstraintVerticalChainStyle(String constraintVerticalChainStyle) {
        Intrinsics.checkNotNullParameter(constraintVerticalChainStyle, "constraintVerticalChainStyle");
        OJson.put(this.mJSONObject, ConstraintEntity.MATCH_CONSTRAINT_VERTICAL_CHAIN_STYLE, constraintVerticalChainStyle);
    }

    public final void setAnim(AnimEntity animEntity) {
        Intrinsics.checkNotNullParameter(animEntity, "animEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ANIM, animEntity.getMJSONObject());
    }

    public final void setSliverAnim(AnimEntity sliverAnimEntity) {
        Intrinsics.checkNotNullParameter(sliverAnimEntity, "sliverAnimEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_SLIVER_ANIM, sliverAnimEntity.getMJSONObject());
    }

    public final void setOnClick(ClickEntity... clickEntities) {
        Intrinsics.checkNotNullParameter(clickEntities, "clickEntities");
        JSONArray jSONArray = new JSONArray();
        for (ClickEntity clickEntity : clickEntities) {
            OJson.put(jSONArray, clickEntity.getMJSONObject());
        }
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, jSONArray);
    }

    public final void setOnClickStartActivity(StartActivityClickEntity startActivityClickEntity) {
        Intrinsics.checkNotNullParameter(startActivityClickEntity, "startActivityClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startActivityClickEntity.getMJSONObject());
    }

    public final void setOnClickStartService(StartServiceClickEntity startServiceClickEntity) {
        Intrinsics.checkNotNullParameter(startServiceClickEntity, "startServiceClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startServiceClickEntity.getMJSONObject());
    }

    public final void setOnClickStartAnim(StartAnimClickEntity startAnimClickEntity) {
        Intrinsics.checkNotNullParameter(startAnimClickEntity, "startAnimClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, startAnimClickEntity.getMJSONObject());
    }

    public final void setOnClickStartContentProvider(ContentProviderClickEntity contentProviderClickEntity) {
        Intrinsics.checkNotNullParameter(contentProviderClickEntity, "contentProviderClickEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, contentProviderClickEntity.getMJSONObject());
    }

    public final void setOnClickApi(ClickApiEntity clickApiEntity) {
        Intrinsics.checkNotNullParameter(clickApiEntity, "clickApiEntity");
        OJson.put(this.mJSONObject, ParserTag.TAG_ONCLICK, clickApiEntity.getMJSONObject());
    }

    /* renamed from: getJSONObject, reason: from getter */
}
