package com.oplus.smartenginehelper.entity;

import com.oplus.smartenginehelper.OJson;

import com.oplus.smartenginehelper.ParserTag;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes4.dex */
public final class ListDataEntity {
    private final JSONArray mJSONArray = new JSONArray();

    public static /* synthetic */ void setItemData$default(ListDataEntity listDataEntity, List list, int i, int i2, int i3, Object obj) {
        if ((i3 & 2) != 0) {
            i = 1;
        }
        if ((i3 & 4) != 0) {
            i2 = 0;
        }
        listDataEntity.setItemData(list, i, i2);
    }

    public final void setItemData(List<? extends ViewEntity> value, int count, int viewType) {
        Intrinsics.checkNotNullParameter(value, "value");
        if (value.isEmpty()) {
            return;
        }
        JSONObject jSONObject = new JSONObject();
        JSONArray jSONArray = new JSONArray();
        Iterator it = value.iterator();
        while (it.hasNext()) {
            OJson.put(jSONArray, ((ViewEntity) it.next()).getMJSONObject());
        }
        OJson.put(jSONObject, ParserTag.DATA_VALUE, jSONArray);
        OJson.put(jSONObject, ParserTag.DATA_SAME_COUNT, count);
        OJson.put(jSONObject, ParserTag.VIEW_TYPE, viewType);
        addItemData(jSONObject);
    }

    public final void setItemData(ListItemData itemData) {
        Intrinsics.checkNotNullParameter(itemData, "itemData");
        setItemData(itemData.getValue(), itemData.getCount(), itemData.getViewType());
    }

    public static /* synthetic */ void setArrayData$default(ListDataEntity listDataEntity, List list, int i, int i2, Object obj) {
        if ((i2 & 2) != 0) {
            i = 1;
        }
        listDataEntity.setArrayData(list, i);
    }

    public final void setArrayData(List<ListItemData> valueArray, int count) {
        Intrinsics.checkNotNullParameter(valueArray, "valueArray");
        JSONObject jSONObject = new JSONObject();
        JSONArray jSONArray = new JSONArray();
        OJson.put(jSONObject, ParserTag.DATA_SAME_COUNT, count);
        Iterator it = valueArray.iterator();
        while (it.hasNext()) {
            OJson.put(jSONArray, getItemDataJson((ListItemData) it.next()));
        }
        OJson.put(jSONObject, ParserTag.DATA_VALUE_ARRAY, jSONArray);
        OJson.put(jSONObject, ParserTag.DATA_SAME_COUNT, count);
        addItemData(jSONObject);
    }

    private final JSONObject getItemDataJson(ListItemData itemData) {
        JSONObject jSONObject = new JSONObject();
        JSONArray jSONArray = new JSONArray();
        Iterator it = itemData.getValue().iterator();
        while (it.hasNext()) {
            OJson.put(jSONArray, ((ViewEntity) it.next()).getMJSONObject());
        }
        OJson.put(jSONObject, ParserTag.DATA_VALUE, jSONArray);
        OJson.put(jSONObject, ParserTag.DATA_SAME_COUNT, itemData.getCount());
        OJson.put(jSONObject, ParserTag.VIEW_TYPE, itemData.getViewType());
        return jSONObject;
    }

    private final void addItemData(JSONObject jsonObject) {
        OJson.put(this.mJSONArray, jsonObject);
    }

    /* renamed from: getJSONArray, reason: from getter */
    public final JSONArray getMJSONArray() {
        return this.mJSONArray;
    }
    /* loaded from: classes4.dex */
    public static final /* data */ class ListItemData {
        private final int count;
        private final List<? extends ViewEntity> value;
        private final int viewType;

        /* JADX WARN: Multi-variable type inference failed */
        public static /* synthetic */ ListItemData copy$default(ListItemData listItemData, List list, int i, int i2, int i3, Object obj) {
            if ((i3 & 1) != 0) {
                list = listItemData.value;
            }
            if ((i3 & 2) != 0) {
                i = listItemData.count;
            }
            if ((i3 & 4) != 0) {
                i2 = listItemData.viewType;
            }
            return listItemData.copy(list, i, i2);
        }

        public final List<? extends ViewEntity> component1() {
            return this.value;
        }

        /* renamed from: component2, reason: from getter */
        public final int getCount() {
            return this.count;
        }

        /* renamed from: component3, reason: from getter */
        public final int getViewType() {
            return this.viewType;
        }

        public final ListItemData copy(List<? extends ViewEntity> value, int count, int viewType) {
            Intrinsics.checkNotNullParameter(value, "value");
            return new ListItemData(value, count, viewType);
        }

        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof ListItemData)) {
                return false;
            }
            ListItemData listItemData = (ListItemData) other;
            return Intrinsics.areEqual(this.value, listItemData.value) && this.count == listItemData.count && this.viewType == listItemData.viewType;
        }

        public int hashCode() {
            List<? extends ViewEntity> list = this.value;
            return ((((list != null ? list.hashCode() : 0) * 31) + Integer.hashCode(this.count)) * 31) + Integer.hashCode(this.viewType);
        }

        public String toString() {
            return "ListItemData(value=" + this.value + ", count=" + this.count + ", viewType=" + this.viewType + ")";
        }

        /* JADX WARN: Multi-variable type inference failed */
        public ListItemData(List<? extends ViewEntity> value, int i, int i2) {
            Intrinsics.checkNotNullParameter(value, "value");
            this.value = value;
            this.count = i;
            this.viewType = i2;
        }

        public final List<? extends ViewEntity> getValue() {
            return this.value;
        }


        public /* synthetic */ ListItemData(List list, int i, int i2, int i3, DefaultConstructorMarker defaultConstructorMarker) {
            this(list, (i3 & 2) != 0 ? 1 : i, (i3 & 4) != 0 ? 0 : i2);
        }

    }
}
