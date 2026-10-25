package com.oplus.vfxsdk.common;

import com.oplus.vfxsdk.common.parameter.IUpdate;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public final class ChannelData {
    public IUpdate update;
    public Object values;
    public String tempKey = "";
    public String name = "";
    public UniformType type = UniformType.Float;
    public int passId = -1;

    /* loaded from: classes.dex */
    public /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;

        static {
            int[] iArr = new int[UniformType.values().length];
            try {
                iArr[UniformType.Float.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                iArr[UniformType.Range.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                iArr[UniformType.Int.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                iArr[UniformType.Vec2.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                iArr[UniformType.Vec3.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                iArr[UniformType.Vec4.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                iArr[UniformType.Color.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            $EnumSwitchMapping$0 = iArr;
        }
    }

    public final String getTempKey() {
        return this.tempKey;
    }

    public final void setTempKey(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.tempKey = str;
    }

    public final String getName() {
        return this.name;
    }

    public final void setName(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.name = str;
    }

    public final UniformType getType() {
        return this.type;
    }

    public final void setType(UniformType uniformType) {
        Intrinsics.checkNotNullParameter(uniformType, "<set-?>");
        this.type = uniformType;
    }

    public final void setUpdate(IUpdate iUpdate) {
        this.update = iUpdate;
    }

    public final void setPassId(int i) {
        this.passId = i;
    }

    public final void initDefaultValue() {
        switch (WhenMappings.$EnumSwitchMapping$0[this.type.ordinal()]) {
            case 1:
            case 2:
                this.values = Float.valueOf(0.0f);
                return;
            case 3:
                this.values = 0;
                return;
            case 4:
                this.values = new float[2];
                return;
            case 5:
                this.values = new float[3];
                return;
            case 6:
            case 7:
                this.values = new float[4];
                return;
            default:
                return;
        }
    }

    public final void addChannel(Object value, int i) {
        Intrinsics.checkNotNullParameter(value, "value");
        switch (WhenMappings.$EnumSwitchMapping$0[this.type.ordinal()]) {
            case 1:
            case 2:
                this.values = (Float) value;
                break;
            case 3:
                this.values = Integer.valueOf(Math.round(((Float) value).floatValue()));
                break;
            case 4:
                if (this.values == null) {
                    this.values = new float[2];
                }
                Object obj = this.values;
                Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.FloatArray");
                ((float[]) obj)[i] = ((Float) value).floatValue();
                break;
            case 5:
                if (this.values == null) {
                    this.values = new float[3];
                }
                Object obj2 = this.values;
                Intrinsics.checkNotNull(obj2, "null cannot be cast to non-null type kotlin.FloatArray");
                ((float[]) obj2)[i] = ((Float) value).floatValue();
                break;
            case 6:
            case 7:
                if (this.values == null) {
                    this.values = new float[4];
                }
                Object obj3 = this.values;
                Intrinsics.checkNotNull(obj3, "null cannot be cast to non-null type kotlin.FloatArray");
                ((float[]) obj3)[i] = ((Float) value).floatValue();
                break;
            default:
                this.values = value;
                break;
        }
        IUpdate iUpdate = this.update;
        if (iUpdate != null) {
            String str = this.name;
            Object obj4 = this.values;
            Intrinsics.checkNotNull(obj4, "null cannot be cast to non-null type kotlin.Any");
            iUpdate.updateValue(str, obj4);
        }
    }

    public final Object getChannel(int i) {
        float f;
        switch (WhenMappings.$EnumSwitchMapping$0[this.type.ordinal()]) {
            case 1:
            case 2:
                Object obj = this.values;
                Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Float");
                return (Float) obj;
            case 3:
                Object obj2 = this.values;
                if (!(obj2 instanceof Integer)) {
                    return 0;
                }
                Intrinsics.checkNotNull(obj2);
                return obj2;
            case 4:
            case 5:
            case 6:
            case 7:
                Object obj3 = this.values;
                if (obj3 instanceof float[]) {
                    Intrinsics.checkNotNull(obj3, "null cannot be cast to non-null type kotlin.FloatArray");
                    f = ((float[]) obj3)[i];
                } else {
                    f = 0.0f;
                }
                return Float.valueOf(f);
            default:
                return new Object();
        }
    }

    public final void setV(Object values) {
        Intrinsics.checkNotNullParameter(values, "values");
        this.values = values;
    }
}
