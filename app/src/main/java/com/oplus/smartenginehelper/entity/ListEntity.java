package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
/* loaded from: classes4.dex */
public final class ListEntity extends ViewEntity {
    public ListEntity(String id) {
        super(id);
        Intrinsics.checkNotNullParameter(id, "id");
        OJson.put(getMJSONObject(), "type", "list");
    }

    public final void setClipToPadding(boolean isClip) {
        OJson.put(getMJSONObject(), ParserTag.CLIP_TO_PADDING, isClip);
    }

    public final void setOrientation(String orientation) {
        OJson.put(getMJSONObject(), "orientation", orientation);
    }

    public final void setSpanCount(int count) {
        OJson.put(getMJSONObject(), ParserTag.SPAN_COUNT, count);
    }

    public final void setReverseLayout(boolean isReverse) {
        OJson.put(getMJSONObject(), ParserTag.REVERSE_LAYOUT, isReverse);
    }

    public final void setLayoutManager(String layout) {
        Intrinsics.checkNotNullParameter(layout, "layout");
        OJson.put(getMJSONObject(), ParserTag.LAYOUT_MANAGER, layout);
    }

    public final void setHasFixedSize(boolean hasFixedSize) {
        OJson.put(getMJSONObject(), ParserTag.HAS_FIXED_SIZE, hasFixedSize);
    }

    public final void setPaginationOnScrollListener(ContentProviderClickEntity listener) {
        Intrinsics.checkNotNullParameter(listener, "listener");
        OJson.put(getMJSONObject(), ParserTag.PAGINATION_SCROLL_LISTENER, listener.getMJSONObject());
    }

    public final void setSupportPageLoad(boolean isSupport) {
        OJson.put(getMJSONObject(), ParserTag.SUPPORT_PAGINATION_LOAD, isSupport);
    }

    public final void setLayout(ListLayoutEntity layout) {
        Intrinsics.checkNotNullParameter(layout, "layout");
        OJson.put(getMJSONObject(), ParserTag.CHILD, layout.getMJSONArray());
    }

    public final void setData(ListDataEntity data) {
        Intrinsics.checkNotNullParameter(data, "data");
        OJson.put(getMJSONObject(), "data", data.getMJSONArray());
    }
}
