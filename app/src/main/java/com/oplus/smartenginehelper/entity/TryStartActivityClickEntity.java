package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import kotlin.Metadata;
/* loaded from: classes4.dex */
public final class TryStartActivityClickEntity extends ClickEntity {
    private ContentProviderClickEntity contentProviderClickEntity;
    private StartActivityClickEntity startActivityClickEntity;

    public TryStartActivityClickEntity() {
        OJson.put(getMJSONObject(), "type", ParserTag.TAG_TRY_ACTIVITY);
    }

    public final StartActivityClickEntity getStartActivityClickEntity() {
        return this.startActivityClickEntity;
    }

    public final void setStartActivityClickEntity(StartActivityClickEntity startActivityClickEntity) {
        if (startActivityClickEntity != null) {
            OJson.put(getMJSONObject(), ParserTag.TAG_ACTIVITY, startActivityClickEntity.getMJSONObject());
        }
        this.startActivityClickEntity = startActivityClickEntity;
    }

    public final ContentProviderClickEntity getContentProviderClickEntity() {
        return this.contentProviderClickEntity;
    }

    public final void setContentProviderClickEntity(ContentProviderClickEntity contentProviderClickEntity) {
        if (contentProviderClickEntity != null) {
            OJson.put(getMJSONObject(), ParserTag.TAG_CP, contentProviderClickEntity.getMJSONObject());
        }
        this.contentProviderClickEntity = contentProviderClickEntity;
    }
}
