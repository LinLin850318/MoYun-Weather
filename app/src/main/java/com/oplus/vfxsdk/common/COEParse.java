package com.oplus.vfxsdk.common;

import android.os.Trace;
import android.util.Base64;
import android.util.Log;
import com.amap.api.maps.AMap;
import com.oplus.pantanal.seedling.constants.TraceConstants;
import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import com.oplus.vfxsdk.common.perf.FileStat;
import com.oplus.vfxsdk.common.perf.StatUtil;
import com.oplus.weather.utils.LanguageCodeUtils;
import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONException;
import java.io.IOException;
import org.json.JSONObject;
/* loaded from: classes.dex */
public final class COEParse {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    private static final Map<String, String> builtinAnimLineMap = MapsKt.mapOf(TuplesKt.to("_translate_", "builtin_translate"), TuplesKt.to("_scale_", "builtin_scale"), TuplesKt.to("_layout_", "builtin_layout"), TuplesKt.to("_rotate_", "builtin_rotate"));
    private final String TAG = "COEParse";

    /* loaded from: classes.dex */
    public /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;

        static {
            int[] iArr = new int[UniformType.values().length];
            try {
                iArr[UniformType.Int.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                iArr[UniformType.Range.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            try {
                iArr[UniformType.Float.ordinal()] = 3;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                iArr[UniformType.Color.ordinal()] = 4;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                iArr[UniformType.Vec2.ordinal()] = 5;
            } catch (NoSuchFieldError unused5) {
            }
            try {
                iArr[UniformType.Vec3.ordinal()] = 6;
            } catch (NoSuchFieldError unused6) {
            }
            try {
                iArr[UniformType.Vec4.ordinal()] = 7;
            } catch (NoSuchFieldError unused7) {
            }
            try {
                iArr[UniformType.Texture.ordinal()] = 8;
            } catch (NoSuchFieldError unused8) {
            }
            try {
                iArr[UniformType.fv.ordinal()] = 9;
            } catch (NoSuchFieldError unused9) {
            }
            $EnumSwitchMapping$0 = iArr;
        }
    }

    public final String getTAG() {
        return this.TAG;
    }

    /* loaded from: classes.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final Map getBuiltinAnimLineMap() {
            return COEParse.builtinAnimLineMap;
        }
    }

    public final COEData parse(byte[] contentBytes, boolean isZip) throws JSONException, IOException {
        HashMap<String, AnimatorValue> parseAnimator;
        int i;
        int i2;
        JSONArray jSONArray;
        JSONArray jSONArray2;
        JSONObject jSONObject;
        JSONArray jSONArray3;
        String str;
        Layer parseLayer;
        Intrinsics.checkNotNullParameter(contentBytes, "contentBytes");
        Trace.beginSection("parseProtocl");
        long currentTimeMillis = System.currentTimeMillis();
        HashMap<String, Object> hashMap = new HashMap<>();
        String str2 = "";
        if (isZip) {
            ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(contentBytes));
            while (true) {
                try {
                    ZipEntry nextEntry = zipInputStream.getNextEntry();
                    if (nextEntry == null) {
                        break;
                    }
                    if (!nextEntry.isDirectory()) {
                        String name = nextEntry.getName();
                        if (Intrinsics.areEqual("data", name)) {
                            StringBuilder sb = new StringBuilder();
                            byte[] bArr = new byte[20480];
                            while (true) {
                                int read = zipInputStream.read(bArr);
                                if (read <= 0) {
                                    break;
                                }
                                Charset UTF_8 = StandardCharsets.UTF_8;
                                Intrinsics.checkNotNullExpressionValue(UTF_8, "UTF_8");
                                sb.append(new String(bArr, 0, read, UTF_8));
                            }
                            String sb2 = sb.toString();
                            Intrinsics.checkNotNullExpressionValue(sb2, "toString(...)");
                            String substring = sb2.substring(2);
                            Intrinsics.checkNotNullExpressionValue(substring, "this as java.lang.String).substring(startIndex)");
                            byte[] decode = Base64.decode(substring, 0);
                            Intrinsics.checkNotNullExpressionValue(decode, "decode(...)");
                            str2 = StringsKt.decodeToString(decode);
                        } else if (((int) nextEntry.getSize()) != 0) {
                            ByteBuffer allocateDirect = ByteBuffer.allocateDirect((int) nextEntry.getSize());
                            Channels.newChannel(zipInputStream).read(allocateDirect);
                            Intrinsics.checkNotNull(name);
                            Intrinsics.checkNotNull(allocateDirect);
                            hashMap.put(name, allocateDirect);
                        }
                    }
                    zipInputStream.closeEntry();
                } finally {
                }
            }
            Unit unit = Unit.INSTANCE;
            CloseableKt.closeFinally(zipInputStream, null);
        }
        if (!isZip) {
            str2 = new String(contentBytes, Charsets.UTF_8);
        }
        JSONObject jSONObject2 = new JSONObject(str2);
        String optString = jSONObject2.optString("name");
        int optInt = jSONObject2.optInt("v");
        int optInt2 = jSONObject2.optInt("mV");
        long optLong = jSONObject2.optLong("cT");
        long optLong2 = jSONObject2.optLong("coeV");
        TransformData parseTransform = parseTransform(jSONObject2);
        JSONArray optJSONArray = jSONObject2.optJSONArray("postProcessor");
        JSONArray optJSONArray2 = jSONObject2.optJSONArray("render");
        JSONObject optJSONObject = jSONObject2.optJSONObject("params");
        JSONArray optJSONArray3 = jSONObject2.optJSONArray("animators");
        HashMap<String, String> parseExprRecord = parseExprRecord(jSONObject2);
        JSONArray optJSONArray4 = jSONObject2.optJSONArray("layers");
        if (optJSONArray2 != null) {
            i = 1;
            parseAnimator = null;
        } else {
            parseAnimator = parseAnimator(optJSONArray3);
            i = 0;
        }
        if (optJSONArray4 != null) {
            i += optJSONArray4.length();
        }
        Layer[] layerArr = new Layer[i];
        int i3 = 0;
        int i4 = 0;
        while (i4 < i) {
            if (i4 == 0 && optJSONArray2 != null) {
                PostProcessorData[] parsePostProcessor = optJSONArray != null ? parsePostProcessor(optJSONArray) : null;
                i2 = optInt;
                RendPass[] parseRenders = parseRenders(optJSONArray2, isZip, hashMap);
                HashMap<String, PassParams[]> parseParams = parseParams(optJSONObject, parseRenders);
                HashMap<String, AnimatorValue> parseAnimator2 = parseAnimator(optJSONArray3);
                Intrinsics.checkNotNull(optString);
                JSONArray jSONArray4 = optJSONArray2;
                str = optString;
                jSONObject = optJSONObject;
                jSONArray = optJSONArray;
                jSONArray2 = jSONArray4;
                jSONArray3 = optJSONArray3;
                parseLayer = new Layer("", str, "Node", parseTransform, parsePostProcessor, parseRenders, parseParams, parseAnimator2, false, false, 0, 0, 0, 7680, null);
            } else {
                i2 = optInt;
                jSONArray = optJSONArray;
                jSONArray2 = optJSONArray2;
                jSONObject = optJSONObject;
                jSONArray3 = optJSONArray3;
                str = optString;
                Intrinsics.checkNotNull(optJSONArray4);
                JSONObject jSONObject3 = optJSONArray4.getJSONObject(i4);
                Intrinsics.checkNotNullExpressionValue(jSONObject3, "getJSONObject(...)");
                parseLayer = parseLayer(jSONObject3, isZip, hashMap, i3);
                i3++;
            }
            layerArr[i4] = parseLayer;
            i4++;
            optJSONArray3 = jSONArray3;
            optString = str;
            optInt = i2;
            optJSONObject = jSONObject;
            optJSONArray = jSONArray;
            optJSONArray2 = jSONArray2;
        }
        int i5 = optInt;
        String str3 = optString;
        hashMap.clear();
        Log.d("COE_LOGGER", this.TAG + "=>parse time: " + (System.currentTimeMillis() - currentTimeMillis));
        StatUtil.Companion companion = StatUtil.Companion;
        Intrinsics.checkNotNull(str3);
        FileStat fileStat = companion.getFileStat(str3);
        if (fileStat != null) {
            fileStat.setFileName(str3);
            fileStat.setFileSize(contentBytes.length);
            fileStat.setLoadProtocolTime((int) (System.currentTimeMillis() - currentTimeMillis));
        }
        Trace.endSection();
        return new COEData(str3, i5, optInt2, optLong, optLong2, layerArr, new COEExpressions(parseExprRecord), parseAnimator);
    }

    public final COEMiniData parseAnimProtoCOE2(byte[] contentBytes) throws JSONException, IOException {
        Intrinsics.checkNotNullParameter(contentBytes, "contentBytes");
        JSONObject jSONObject = new JSONObject(new String(contentBytes, Charsets.UTF_8));
        HashMap<String, AnimatorValue> parseAnimator = parseAnimator(jSONObject.optJSONArray("animators"));
        HashMap<String, String> parseExprRecord = parseExprRecord(jSONObject);
        return new COEMiniData(parseAnimator, new COEExpressions(parseExprRecord), parseExprExtra(jSONObject));
    }

    private final HashMap<String, String> parseExprRecord(JSONObject jsonObject) throws JSONException {
        JSONArray optJSONArray = jsonObject.optJSONArray("exprRecord");
        if (optJSONArray == null) {
            return null;
        }
        IntRange until = RangesKt.until(0, optJSONArray.length());
        ArrayList arrayList = new ArrayList();
        Iterator it = until.iterator();
        while (it.hasNext()) {
            JSONArray jSONArray = optJSONArray.getJSONArray(((IntIterator) it).nextInt());
            Pair pair = jSONArray.length() >= 2 ? TuplesKt.to(jSONArray.getString(0), jSONArray.get(1).toString()) : null;
            if (pair != null) {
                arrayList.add(pair);
            }
        }
        Map mutableMap = MapsKt.toMutableMap(MapsKt.toMap(arrayList));
        Intrinsics.checkNotNull(mutableMap, "null cannot be cast to non-null type java.util.HashMap<kotlin.String, kotlin.String>{ kotlin.collections.TypeAliasesKt.HashMap<kotlin.String, kotlin.String> }");
        return (HashMap) mutableMap;
    }

    private final ExprExtra[] parseExprExtra(JSONObject jsonObject) throws JSONException {
        String[] strArr;
        JSONArray optJSONArray = jsonObject.optJSONArray("exprExtra");
        if (optJSONArray == null) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        int length = optJSONArray.length();
        for (int i = 0; i < length; i++) {
            JSONObject jSONObject = optJSONArray.getJSONObject(i);
            String optString = jSONObject.optString("nodeId");
            String optString2 = jSONObject.optString("type");
            JSONArray optJSONArray2 = jSONObject.optJSONArray(ParserTag.DATA_VALUE);
            if (optJSONArray2 != null) {
                int length2 = optJSONArray2.length();
                strArr = new String[length2];
                for (int i2 = 0; i2 < length2; i2++) {
                    strArr[i2] = optJSONArray2.optString(i2, "");
                }
            } else {
                strArr = new String[0];
            }
            Intrinsics.checkNotNull(optString);
            Intrinsics.checkNotNull(optString2);
            arrayList.add(new ExprExtra(optString, optString2, strArr));
        }
        return (ExprExtra[]) arrayList.toArray(new ExprExtra[0]);
    }

    private final boolean parseAnimKey(JSONObject animKeys, String key, ArrayList<AnimKey> animValues) throws JSONException {
        if (animKeys.optJSONArray(key) == null) {
            return false;
        }
        int length = animKeys.getJSONArray(key).length();
        for (int i = 0; i < length; i++) {
            JSONObject jSONObject = animKeys.getJSONArray(key).getJSONObject(i);
            float optDouble = (float) jSONObject.optDouble("time");
            float optDouble2 = (float) jSONObject.optDouble(ParserTag.DATA_VALUE);
            String optString = jSONObject.optString("type");
            String optString2 = jSONObject.optString("expr", null);
            String optString3 = jSONObject.optString("ipol", "bezier");
            Intrinsics.checkNotNull(jSONObject);
            float[] parseFloatArray = parseFloatArray(jSONObject, "bezier", COEParseKt.getDefaultBezier());
            float[] parseFloatArray2 = parseFloatArray(jSONObject, "spring", COEParseKt.getDefaultSpring());
            COEParseKt.correctBezier(parseFloatArray);
            Intrinsics.checkNotNull(optString);
            Intrinsics.checkNotNull(optString3);
            animValues.add(new AnimKey(optDouble, optDouble2, optString, optDouble2, optString3, parseFloatArray, parseFloatArray2, optString2, null, 256, null));
        }
        return true;
    }

    private final float[] parseFloatArray(JSONObject json, String key, float[] r5) throws JSONException {
        JSONArray optJSONArray = json.optJSONArray(key);
        if (optJSONArray == null) {
            return r5;
        }
        IntRange until = RangesKt.until(0, optJSONArray.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator it = until.iterator();
        while (it.hasNext()) {
            arrayList.add(Float.valueOf((float) optJSONArray.getDouble(((IntIterator) it).nextInt())));
        }
        return CollectionsKt.toFloatArray(arrayList);
    }

    private final Object[] parseUniformValue(UniformType type, JSONObject paramJSON) throws JSONException {
        switch (type == null ? -1 : WhenMappings.$EnumSwitchMapping$0[type.ordinal()]) {
            case 1:
                return new Object[]{Integer.valueOf(paramJSON.getInt(ParserTag.DATA_VALUE))};
            case 2:
            case 3:
                return new Object[]{Float.valueOf((float) paramJSON.getDouble(ParserTag.DATA_VALUE))};
            case 4:
                JSONArray jSONArray = paramJSON.getJSONArray(ParserTag.DATA_VALUE);
                return new Object[]{Float.valueOf((float) jSONArray.getDouble(0)), Float.valueOf((float) jSONArray.getDouble(1)), Float.valueOf((float) jSONArray.getDouble(2)), Float.valueOf((float) jSONArray.getDouble(3))};
            case 5:
                JSONArray jSONArray2 = paramJSON.getJSONArray(ParserTag.DATA_VALUE);
                return new Object[]{Float.valueOf((float) jSONArray2.getDouble(0)), Float.valueOf((float) jSONArray2.getDouble(1))};
            case 6:
                JSONArray jSONArray3 = paramJSON.getJSONArray(ParserTag.DATA_VALUE);
                return new Object[]{Float.valueOf((float) jSONArray3.getDouble(0)), Float.valueOf((float) jSONArray3.getDouble(1)), Float.valueOf((float) jSONArray3.getDouble(2))};
            case 7:
                JSONArray jSONArray4 = paramJSON.getJSONArray(ParserTag.DATA_VALUE);
                return new Object[]{Float.valueOf((float) jSONArray4.getDouble(0)), Float.valueOf((float) jSONArray4.getDouble(1)), Float.valueOf((float) jSONArray4.getDouble(2)), Float.valueOf((float) jSONArray4.getDouble(3))};
            default:
                return new Object[0];
        }
    }

    public static /* synthetic */ Layer parseLayer$default(COEParse cOEParse, JSONObject jSONObject, boolean z, HashMap hashMap, int i, int i2, Object obj) throws JSONException {
        if ((i2 & 8) != 0) {
            i = 0;
        }
        return cOEParse.parseLayer(jSONObject, z, hashMap, i);
    }

    private final Layer parseLayer(JSONObject layerJSONObject, boolean isZip, HashMap<String, Object> urlMap, int defaultLayerOrder) throws JSONException {
        HashMap<String, PassParams[]> hashMap;
        boolean optBoolean = layerJSONObject.optBoolean("enableBlend", false);
        boolean optBoolean2 = layerJSONObject.optBoolean("enable", true);
        int optInt = layerJSONObject.optInt("blendSfactor");
        int optInt2 = layerJSONObject.optInt("blendDfactor");
        String optString = layerJSONObject.optString("id", "");
        String optString2 = layerJSONObject.optString("type", "Node");
        String optString3 = layerJSONObject.optString("name", "");
        int optInt3 = layerJSONObject.optInt("order", defaultLayerOrder);
        TransformData parseTransform = parseTransform(layerJSONObject);
        JSONArray optJSONArray = layerJSONObject.optJSONArray("postProcessor");
        PostProcessorData[] parsePostProcessor = optJSONArray != null ? parsePostProcessor(optJSONArray) : null;
        JSONArray optJSONArray2 = layerJSONObject.optJSONArray("render");
        RendPass[] parseRenders = optJSONArray2 != null ? parseRenders(optJSONArray2, isZip, urlMap) : null;
        JSONObject optJSONObject = layerJSONObject.optJSONObject("params");
        if (optJSONObject != null) {
            Intrinsics.checkNotNull(parseRenders);
            hashMap = parseParams(optJSONObject, parseRenders);
        } else {
            hashMap = null;
        }
        JSONArray optJSONArray3 = layerJSONObject.optJSONArray("animators");
        HashMap<String, AnimatorValue> parseAnimator = optJSONArray3 != null ? parseAnimator(optJSONArray3) : null;
        Intrinsics.checkNotNull(optString);
        Intrinsics.checkNotNull(optString3);
        Intrinsics.checkNotNull(optString2);
        Intrinsics.checkNotNull(parseRenders);
        return new Layer(optString, optString3, optString2, parseTransform, parsePostProcessor, parseRenders, hashMap, parseAnimator, optBoolean, optBoolean2, optInt, optInt2, optInt3);
    }

    private final TransformData parseTransform(JSONObject layerJSONObject) throws JSONException {
        Float[] fArr;
        String[] strArr;
        Float[] fArr2;
        Float[] fArr3;
        JSONArray optJSONArray = layerJSONObject.optJSONArray(ParserTag.CHILD_LAYOUT);
        if (optJSONArray != null) {
            IntRange until = RangesKt.until(0, optJSONArray.length());
            ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
            Iterator it = until.iterator();
            while (it.hasNext()) {
                arrayList.add(Float.valueOf((float) optJSONArray.getDouble(((IntIterator) it).nextInt())));
            }
            fArr = (Float[]) arrayList.toArray(new Float[0]);
        } else {
            fArr = null;
        }
        JSONArray optJSONArray2 = layerJSONObject.optJSONArray("layout_expr");
        if (optJSONArray2 != null) {
            IntRange until2 = RangesKt.until(0, optJSONArray2.length());
            ArrayList arrayList2 = new ArrayList(CollectionsKt.collectionSizeOrDefault(until2, 10));
            Iterator it2 = until2.iterator();
            while (it2.hasNext()) {
                arrayList2.add(optJSONArray2.optString(((IntIterator) it2).nextInt()));
            }
            strArr = (String[]) arrayList2.toArray(new String[0]);
        } else {
            strArr = null;
        }
        JSONArray optJSONArray3 = layerJSONObject.optJSONArray("scale");
        if (optJSONArray3 != null) {
            IntRange until3 = RangesKt.until(0, optJSONArray3.length());
            ArrayList arrayList3 = new ArrayList(CollectionsKt.collectionSizeOrDefault(until3, 10));
            Iterator it3 = until3.iterator();
            while (it3.hasNext()) {
                arrayList3.add(Float.valueOf((float) optJSONArray3.getDouble(((IntIterator) it3).nextInt())));
            }
            fArr2 = (Float[]) arrayList3.toArray(new Float[0]);
        } else {
            fArr2 = null;
        }
        JSONArray optJSONArray4 = layerJSONObject.optJSONArray("rotate");
        if (optJSONArray4 != null) {
            IntRange until4 = RangesKt.until(0, optJSONArray4.length());
            ArrayList arrayList4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(until4, 10));
            Iterator it4 = until4.iterator();
            while (it4.hasNext()) {
                arrayList4.add(Float.valueOf((float) optJSONArray4.getDouble(((IntIterator) it4).nextInt())));
            }
            fArr3 = (Float[]) arrayList4.toArray(new Float[0]);
        } else {
            fArr3 = null;
        }
        if (fArr == null || fArr2 == null || fArr3 == null) {
            return null;
        }
        return new TransformData(fArr, strArr, fArr2, fArr3);
    }

    private final PostProcessorData[] parsePostProcessor(JSONArray postProcessorJSONArray) throws JSONException {
        if (postProcessorJSONArray.length() == 0) {
            return null;
        }
        int length = postProcessorJSONArray.length();
        PostProcessorData[] postProcessorDataArr = new PostProcessorData[length];
        for (int i = 0; i < length; i++) {
            JSONObject jSONObject = postProcessorJSONArray.getJSONObject(i);
            String optString = jSONObject.optString("id");
            JSONArray optJSONArray = jSONObject.optJSONArray("properties");
            HashMap hashMap = new HashMap();
            if (optJSONArray != null) {
                int length2 = optJSONArray.length();
                Unit[] unitArr = new Unit[length2];
                for (int i2 = 0; i2 < length2; i2++) {
                    JSONObject jSONObject2 = optJSONArray.getJSONObject(i2);
                    Intrinsics.checkNotNull(jSONObject2);
                    Pair parseUniform$default = parseUniform$default(this, jSONObject2, false, null, 4, null);
                    hashMap.put((String) parseUniform$default.getFirst(), (Uniform) parseUniform$default.getSecond());
                    unitArr[i2] = Unit.INSTANCE;
                }
            }
            Intrinsics.checkNotNull(optString);
            postProcessorDataArr[i] = new PostProcessorData(optString, hashMap);
        }
        return postProcessorDataArr;
    }

    private final RendPass[] parseRenders(JSONArray rendersJSONArray, boolean isZip, HashMap<String, Object> urlMap) throws JSONException {
        int length = rendersJSONArray.length();
        RendPass[] rendPassArr = new RendPass[length];
        int i = 0;
        int i2 = 0;
        while (i < length) {
            JSONObject jSONObject = rendersJSONArray.getJSONObject(i);
            Intrinsics.checkNotNull(jSONObject);
            rendPassArr[i] = parseRender(jSONObject, isZip, urlMap, i2);
            i++;
            i2++;
        }
        return rendPassArr;
    }

    private final Effect[] parseEffects(JSONArray effectJSONArray, boolean isZip, HashMap<String, Object> urlMap) throws JSONException {
        if (effectJSONArray != null && effectJSONArray.length() != 0) {
            int length = effectJSONArray.length();
            Effect[] effectArr = new Effect[length];
            for (int i = 0; i < length; i++) {
                JSONObject jSONObject = effectJSONArray.getJSONObject(i);
                String optString = jSONObject.optString(LanguageCodeUtils.LANGUAGE_CS);
                int optInt = jSONObject.optInt(ParserTag.DATA_VALUE);
                JSONArray optJSONArray = jSONObject.optJSONArray("uniforms");
                HashMap hashMap = new HashMap();
                if (optJSONArray != null) {
                    int length2 = optJSONArray.length();
                    for (int i2 = 0; i2 < length2; i2++) {
                        JSONObject jSONObject2 = optJSONArray.getJSONObject(i2);
                        Intrinsics.checkNotNull(jSONObject2);
                        Pair<String, Uniform> parseUniform = parseUniform(jSONObject2, isZip, urlMap);
                        hashMap.put((String) parseUniform.getFirst(), (Uniform) parseUniform.getSecond());
                    }
                    Unit unit = Unit.INSTANCE;
                }
                effectArr[i] = new Effect(optInt, optString, hashMap);
            }
            return effectArr;
        }
        return new Effect[0];
    }

    public static /* synthetic */ RendPass parseRender$default(COEParse cOEParse, JSONObject jSONObject, boolean z, HashMap hashMap, int i, int i2, Object obj) throws JSONException {
        if ((i2 & 8) != 0) {
            i = 0;
        }
        return cOEParse.parseRender(jSONObject, z, hashMap, i);
    }

    private final RendPass parseRender(JSONObject renderJSONObject, boolean isZip, HashMap<String, Object> urlMap, int defaultOrder) throws JSONException {
        String str;
        String str2;
        int i;
        String str3;
        StatusAnim[] statusAnimArr;
        String optString = renderJSONObject.optString("vs");
        String optString2 = renderJSONObject.optString("fs");
        String optString3 = renderJSONObject.optString(LanguageCodeUtils.LANGUAGE_CS);
        int optInt = renderJSONObject.optInt("order", defaultOrder);
        JSONArray optJSONArray = renderJSONObject.optJSONArray("uniforms");
        JSONArray optJSONArray2 = renderJSONObject.optJSONArray("status");
        Effect[] parseEffects = parseEffects(renderJSONObject.optJSONArray("effects"), isZip, urlMap);
        HashMap hashMap = new HashMap();
        if (optJSONArray2 != null) {
            int length = optJSONArray2.length();
            statusAnimArr = new StatusAnim[length];
            int i2 = 0;
            while (i2 < length) {
                JSONObject jSONObject = optJSONArray2.getJSONObject(i2);
                String optString4 = jSONObject.optString("name");
                JSONArray jSONArray = optJSONArray2;
                JSONArray optJSONArray3 = jSONObject.optJSONArray("anims");
                int length2 = optJSONArray3.length();
                String str4 = optString;
                Anim[] animArr = new Anim[length2];
                String str5 = optString2;
                int i3 = 0;
                while (i3 < length2) {
                    int i4 = optInt;
                    JSONObject jSONObject2 = optJSONArray3.getJSONObject(i3);
                    JSONArray jSONArray2 = optJSONArray3;
                    String optString5 = jSONObject2.optString("uniformName");
                    String optString6 = jSONObject2.optString("type");
                    JSONArray optJSONArray4 = jSONObject2.optJSONArray("beizer");
                    int i5 = i3;
                    Object opt = jSONObject2.opt(ParserTag.DATA_VALUE);
                    long optLong = jSONObject2.optLong(ParserTag.TAG_DURATION);
                    int length3 = optJSONArray4.length();
                    Float[] fArr = new Float[length3];
                    int i6 = 0;
                    while (i6 < length3) {
                        fArr[i6] = Float.valueOf((float) optJSONArray4.getDouble(i6));
                        i6++;
                        optString3 = optString3;
                        length = length;
                    }
                    Intrinsics.checkNotNull(optString5);
                    Intrinsics.checkNotNull(optString6);
                    Intrinsics.checkNotNull(opt);
                    animArr[i5] = new Anim(optString5, optString6, fArr, opt, optLong);
                    i3 = i5 + 1;
                    optInt = i4;
                    optJSONArray3 = jSONArray2;
                }
                Intrinsics.checkNotNull(optString4);
                statusAnimArr[i2] = new StatusAnim(optString4, animArr);
                i2++;
                optJSONArray2 = jSONArray;
                optString = str4;
                optString2 = str5;
            }
            str = optString;
            str2 = optString2;
            i = optInt;
            str3 = optString3;
        } else {
            str = optString;
            str2 = optString2;
            i = optInt;
            str3 = optString3;
            statusAnimArr = null;
        }
        StatusAnim[] statusAnimArr2 = statusAnimArr;
        if (optJSONArray != null) {
            int length4 = optJSONArray.length();
            for (int i7 = 0; i7 < length4; i7++) {
                JSONObject jSONObject3 = optJSONArray.getJSONObject(i7);
                Intrinsics.checkNotNull(jSONObject3);
                Pair<String, Uniform> parseUniform = parseUniform(jSONObject3, isZip, urlMap);
                hashMap.put((String) parseUniform.getFirst(), (Uniform) parseUniform.getSecond());
            }
        }
        Intrinsics.checkNotNull(str);
        Intrinsics.checkNotNull(str2);
        return new RendPass(str, str2, i, hashMap, statusAnimArr2, str3, parseEffects);
    }

    private final UniformType parseUniformType(JSONObject uniformJSONObject) throws JSONException {
        Object obj;
        String optString = uniformJSONObject.optString("type");
        Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
        String lowerCase = optString.toLowerCase(Locale.ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "this as java.lang.String).toLowerCase(Locale.ROOT)");
        Iterator it = java.util.Arrays.asList(UniformType.values()).iterator();
        while (true) {
            if (!it.hasNext()) {
                obj = null;
                break;
            }
            obj = it.next();
            String lowerCase2 = ((UniformType) obj).name().toLowerCase(Locale.ROOT);
            Intrinsics.checkNotNullExpressionValue(lowerCase2, "this as java.lang.String).toLowerCase(Locale.ROOT)");
            if (Intrinsics.areEqual(lowerCase2, lowerCase)) {
                break;
            }
        }
        UniformType uniformType = (UniformType) obj;
        return uniformType == null ? UniformType.Float : uniformType;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ Pair parseUniform$default(COEParse cOEParse, JSONObject jSONObject, boolean z, HashMap hashMap, int i, Object obj) throws JSONException {
        if ((i & 4) != 0) {
            hashMap = null;
        }
        return cOEParse.parseUniform(jSONObject, z, hashMap);
    }

    /* JADX WARN: Removed duplicated region for block: B:13:0x0130  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final Pair<String, Uniform> parseUniform(JSONObject uniformJSONObject, boolean isZip, HashMap<String, Object> urlMap) throws JSONException {
        Object valueOf;
        float f;
        float f2;
        Object obj;
        Float valueOf2 = Float.valueOf(0.0f);
        int id = getId(uniformJSONObject);
        String optString = uniformJSONObject.optString("uniformName");
        UniformType parseUniformType = parseUniformType(uniformJSONObject);
        int optInt = uniformJSONObject.optInt("w");
        int optInt2 = uniformJSONObject.optInt("h");
        float optDouble = (float) uniformJSONObject.optDouble("x");
        float optDouble2 = (float) uniformJSONObject.optDouble("y");
        float optDouble3 = (float) uniformJSONObject.optDouble("z");
        float optDouble4 = (float) uniformJSONObject.optDouble("w");
        int optInt3 = uniformJSONObject.optInt("format", 0);
        boolean optBoolean = uniformJSONObject.optBoolean("flip", true);
        int optInt4 = uniformJSONObject.optInt("wrapMode", 10497);
        String optString2 = uniformJSONObject.optString("mediaType");
        int optInt5 = uniformJSONObject.optInt("colorMode", 32856);
        int i = WhenMappings.$EnumSwitchMapping$0[parseUniformType.ordinal()];
        int i2 = optInt;
        if (i == 1) {
            valueOf = Integer.valueOf(uniformJSONObject.optInt(ParserTag.DATA_VALUE, 0));
        } else {
            if (i == 4) {
                optDouble = (float) uniformJSONObject.optDouble("x");
                float optDouble5 = (float) uniformJSONObject.optDouble("y");
                optDouble3 = (float) uniformJSONObject.optDouble("z");
                float optDouble6 = (float) uniformJSONObject.optDouble("w");
                obj = new Float[]{Float.valueOf(optDouble), Float.valueOf(optDouble5), Float.valueOf(optDouble3), Float.valueOf(optDouble6)};
                f = optDouble6;
                f2 = optDouble5;
                if (parseUniformType == UniformType.FBO) {
                }
                int i3 = i2;
                Intrinsics.checkNotNull(optString);
                Integer valueOf3 = Integer.valueOf(optInt4);
                Intrinsics.checkNotNull(optString2);
                return new Pair<>(optString, new Uniform(id, optString, parseUniformType, obj, optDouble, f2, optDouble3, f, i3, optInt2, optInt3, optBoolean, valueOf3, optString2, null, Integer.valueOf(optInt5), 16384, null));
            }
            if (i != 8) {
                if (i == 9) {
                    valueOf = parseFloatArray(uniformJSONObject, ParserTag.DATA_VALUE, ArraysKt.toFloatArray(new Float[]{valueOf2, valueOf2, valueOf2, valueOf2}));
                } else {
                    valueOf = Float.valueOf((float) uniformJSONObject.optDouble(ParserTag.DATA_VALUE));
                }
            } else if (isZip) {
                String optString3 = uniformJSONObject.optString(ParserTag.DATA_VALUE);
                if (optString3 != null && optString3.startsWith("url://id/") && urlMap != null) {
                    Intrinsics.checkNotNull(optString3);
                    String substring = optString3.substring(9);
                    Intrinsics.checkNotNullExpressionValue(substring, "this as java.lang.String).substring(startIndex)");
                    valueOf = urlMap.get(substring);
                } else {
                    obj = null;
                    f2 = optDouble2;
                    f = optDouble4;
                    if (parseUniformType == UniformType.FBO) {
                        if (i2 == 0) {
                            i2 = 100;
                        }
                        if (optInt2 == 0) {
                            optInt2 = 100;
                        }
                    }
                    int i32 = i2;
                    Intrinsics.checkNotNull(optString);
                    Integer valueOf32 = Integer.valueOf(optInt4);
                    Intrinsics.checkNotNull(optString2);
                    return new Pair<>(optString, new Uniform(id, optString, parseUniformType, obj, optDouble, f2, optDouble3, f, i32, optInt2, optInt3, optBoolean, valueOf32, optString2, null, Integer.valueOf(optInt5), 16384, null));
                }
            } else {
                valueOf = uniformJSONObject.optString(ParserTag.DATA_VALUE);
            }
        }
        obj = valueOf;
        f2 = optDouble2;
        f = optDouble4;
        if (parseUniformType == UniformType.FBO) {
        }
        int i322 = i2;
        Intrinsics.checkNotNull(optString);
        Integer valueOf322 = Integer.valueOf(optInt4);
        Intrinsics.checkNotNull(optString2);
        return new Pair<>(optString, new Uniform(id, optString, parseUniformType, obj, optDouble, f2, optDouble3, f, i322, optInt2, optInt3, optBoolean, valueOf322, optString2, null, Integer.valueOf(optInt5), 16384, null));
    }

    private final HashMap<String, PassParams[]> parseParams(JSONObject params, RendPass[] rendPassArray) throws JSONException {
        Iterator<String> keys;
        String str;
        Iterator<String> it;
        String str2;
        JSONObject jSONObject = params;
        String str3 = "bezier";
        HashMap hashMap = jSONObject != null ? new HashMap() : null;
        if (jSONObject != null && (keys = jSONObject.keys()) != null) {
            while (keys.hasNext()) {
                String next = keys.next();
                JSONArray jSONArray = jSONObject.getJSONArray(next);
                ArrayList arrayList = new ArrayList();
                int length = jSONArray.length();
                int i = 0;
                while (i < length) {
                    ArrayList arrayList2 = new ArrayList();
                    JSONObject jSONObject2 = jSONArray.getJSONObject(i);
                    Iterator<String> keys2 = jSONObject2.keys();
                    Intrinsics.checkNotNullExpressionValue(keys2, "keys(...)");
                    while (keys2.hasNext()) {
                        String next2 = keys2.next();
                        try {
                            Uniform uniform = rendPassArray[i].getUniforms().get(next2);
                            UniformType type = uniform != null ? uniform.getType() : null;
                            JSONObject jSONObject3 = jSONObject2.getJSONObject(next2);
                            it = keys2;
                            try {
                                int optInt = jSONObject3.optInt(ClickApiEntity.DELAY);
                                long optLong = jSONObject3.optLong(ParserTag.TAG_DURATION);
                                String optString = jSONObject3.optString("ipol", str3);
                                Intrinsics.checkNotNull(jSONObject3);
                                float[] parseFloatArray = parseFloatArray(jSONObject3, str3, COEParseKt.getDefaultBezier());
                                COEParseKt.correctBezier(parseFloatArray);
                                str = str3;
                                try {
                                    float[] parseFloatArray2 = parseFloatArray(jSONObject3, "spring", COEParseKt.getDefaultSpring());
                                    Object[] parseUniformValue = parseUniformValue(type, jSONObject3);
                                    if (!(parseUniformValue.length == 0) && type != null) {
                                        Intrinsics.checkNotNull(next2);
                                        Intrinsics.checkNotNull(optString);
                                        try {
                                            UniformValue uniformValue = new UniformValue(next2, type, parseUniformValue, optInt, optLong, optString, parseFloatArray, parseFloatArray2);
                                            str2 = next2;
                                            try {
                                                arrayList2.add(uniformValue);
                                            } catch (Exception e2) {
                                                Exception e = e2;
                                                e.printStackTrace();
                                                Log.e("COE_LOGGER", this.TAG + "=>Error processing uniform " + str2, e);
                                                keys2 = it;
                                                str3 = str;
                                            }
                                        } catch (Exception e4) {
                                            Exception e = e4;
                                            str2 = next2;
                                        }
                                    }
                                } catch (JSONException e5) {
                                    Exception e = e5;
                                    str2 = next2;
                                    e.printStackTrace();
                                    Log.e("COE_LOGGER", this.TAG + "=>Error parsing JSON for uniform " + str2, e);
                                    keys2 = it;
                                    str3 = str;
                                } catch (Exception e6) {
                                    Exception e = e6;
                                    str2 = next2;
                                    e.printStackTrace();
                                    Log.e("COE_LOGGER", this.TAG + "=>Error processing uniform " + str2, e);
                                    keys2 = it;
                                    str3 = str;
                                }
                            } catch (JSONException e7) {
                                Exception e = e7;
                                str = str3;
                            } catch (Exception e8) {
                                Exception e = e8;
                                str = str3;
                            }
                        } catch (JSONException e9) {
                            Exception e = e9;
                            str = str3;
                            it = keys2;
                        } catch (Exception e10) {
                            Exception e = e10;
                            str = str3;
                            it = keys2;
                        }
                        keys2 = it;
                        str3 = str;
                    }
                    arrayList.add(new PassParams((UniformValue[]) arrayList2.toArray(new UniformValue[0])));
                    i++;
                    str3 = str3;
                }
                String str4 = str3;
                if (hashMap != null) {
                    Intrinsics.checkNotNull(next);
                    hashMap.put(next, arrayList.toArray(new PassParams[0]));
                }
                jSONObject = params;
                str3 = str4;
            }
        }
        return hashMap;
    }

    private final int getId(JSONObject json) throws JSONException {
        try {
            return json.optInt("id");
        } catch (Error unused) {
            return 0;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:89:0x02d2  */
    /* JADX WARN: Removed duplicated region for block: B:91:0x02d5 A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final HashMap<String, AnimatorValue> parseAnimator(JSONArray animators) throws JSONException {
        int i;
        int i2;
        AnimLine animLine;
        JSONArray optJSONArray;
        String str;
        float f;
        UniformType uniformType;
        COEParse cOEParse = this;
        JSONArray jSONArray = animators;
        HashMap<String, AnimatorValue> hashMap = jSONArray != null ? new HashMap<>() : null;
        if (jSONArray != null) {
            int length = jSONArray.length();
            int i3 = 0;
            while (i3 < length) {
                JSONObject optJSONObject = jSONArray.optJSONObject(i3);
                if (optJSONObject != null) {
                    int id = cOEParse.getId(optJSONObject);
                    String optString = optJSONObject.optString("name");
                    float optDouble = (float) optJSONObject.optDouble(ParserTag.TAG_DURATION);
                    ArrayList arrayList = new ArrayList();
                    JSONArray optJSONArray2 = optJSONObject.optJSONArray("animLines");
                    if (optJSONArray2 != null) {
                        int length2 = optJSONArray2.length();
                        int i4 = 0;
                        while (i4 < length2) {
                            int i5 = length;
                            JSONObject jSONObject = optJSONObject.getJSONArray("animLines").getJSONObject(i4);
                            String optString2 = jSONObject.optString("nodeId");
                            String optString3 = jSONObject.optString("key");
                            int i6 = i3;
                            String optString4 = jSONObject.optString("name");
                            int i7 = id;
                            Intrinsics.checkNotNullExpressionValue(optString4, "optString(...)");
                            String str2 = optString4.substring(optString4.lastIndexOf('.') + 1);
                            Intrinsics.checkNotNull(jSONObject);
                            UniformType parseUniformType = cOEParse.parseUniformType(jSONObject);
                            float optDouble2 = (float) jSONObject.optDouble("lastTime");
                            JSONObject optJSONObject2 = jSONObject.optJSONObject("animKeys");
                            if (optJSONObject2 != null) {
                                Map<String, String> map = builtinAnimLineMap;
                                if (map.get(optString3) != null) {
                                    String str3 = map.get(optString3);
                                    Intrinsics.checkNotNull(str3);
                                    str = str3;
                                } else {
                                    str = str2;
                                }
                                switch (WhenMappings.$EnumSwitchMapping$0[parseUniformType.ordinal()]) {
                                    case 1:
                                    case 2:
                                    case 3:
                                        ArrayList<AnimKey> arrayList2 = new ArrayList<>();
                                        cOEParse.parseAnimKey(optJSONObject2, ParserTag.DATA_VALUE, arrayList2);
                                        Intrinsics.checkNotNull(optString2);
                                        Intrinsics.checkNotNull(optString3);
                                        arrayList.add(new AnimLine(optString2, optString3, str, parseUniformType, 0, optDouble2, (IKey[]) arrayList2.toArray(new IKey[0]), null));
                                        break;
                                    case 4:
                                    case 5:
                                    case 6:
                                    case 7:
                                        ArrayList<AnimKey> arrayList3 = new ArrayList<>();
                                        ChannelData channelData = new ChannelData();
                                        UniformType uniformType2 = UniformType.Color;
                                        if (cOEParse.parseAnimKey(optJSONObject2, parseUniformType == uniformType2 ? "r" : "x", arrayList3)) {
                                            Intrinsics.checkNotNull(optString2);
                                            Intrinsics.checkNotNull(optString3);
                                            f = optDouble2;
                                            AnimLine animLine2 = new AnimLine(optString2, optString3, str, parseUniformType, 0, f, (IKey[]) arrayList3.toArray(new IKey[0]), channelData);
                                            uniformType = parseUniformType;
                                            arrayList.add(animLine2);
                                        } else {
                                            f = optDouble2;
                                            uniformType = parseUniformType;
                                        }
                                        ArrayList<AnimKey> arrayList4 = new ArrayList<>();
                                        if (cOEParse.parseAnimKey(optJSONObject2, uniformType == uniformType2 ? "g" : "y", arrayList4)) {
                                            Intrinsics.checkNotNull(optString2);
                                            Intrinsics.checkNotNull(optString3);
                                            arrayList.add(new AnimLine(optString2, optString3, str, uniformType, 1, f, (IKey[]) arrayList4.toArray(new IKey[0]), channelData));
                                        }
                                        if (uniformType == UniformType.Vec3 || uniformType == UniformType.Vec4 || uniformType == uniformType2) {
                                            ArrayList<AnimKey> arrayList5 = new ArrayList<>();
                                            if (cOEParse.parseAnimKey(optJSONObject2, uniformType == uniformType2 ? "b" : "z", arrayList5)) {
                                                Intrinsics.checkNotNull(optString2);
                                                Intrinsics.checkNotNull(optString3);
                                                arrayList.add(new AnimLine(optString2, optString3, str, uniformType, 2, f, (IKey[]) arrayList5.toArray(new IKey[0]), channelData));
                                            }
                                        }
                                        if (uniformType != UniformType.Vec4 && uniformType != uniformType2) {
                                            break;
                                        } else {
                                            ArrayList<AnimKey> arrayList6 = new ArrayList<>();
                                            if (cOEParse.parseAnimKey(optJSONObject2, uniformType == uniformType2 ? "a" : "w", arrayList6)) {
                                                Intrinsics.checkNotNull(optString2);
                                                Intrinsics.checkNotNull(optString3);
                                                arrayList.add(new AnimLine(optString2, optString3, str, uniformType, 3, f, (IKey[]) arrayList6.toArray(new IKey[0]), channelData));
                                                break;
                                            } else {
                                                break;
                                            }
                                        }
                                }
                            }
                            i4++;
                            length = i5;
                            i3 = i6;
                            id = i7;
                        }
                        i = length;
                        i2 = i3;
                        int i8 = id;
                        JSONObject optJSONObject3 = optJSONObject.optJSONObject("eventLine");
                        if (optJSONObject3 != null) {
                            String optString5 = optJSONObject3.optString("nodeId");
                            float optDouble3 = (float) optJSONObject3.optDouble("lastTime");
                            JSONObject optJSONObject4 = optJSONObject3.optJSONObject("animKeys");
                            if (optJSONObject4 != null && (optJSONArray = optJSONObject4.optJSONArray(TraceConstants.INTELLIGENT_DATA_EVENT)) != null) {
                                ArrayList arrayList7 = new ArrayList();
                                int length3 = optJSONArray.length();
                                for (int i9 = 0; i9 < length3; i9++) {
                                    JSONObject jSONObject2 = optJSONArray.getJSONObject(i9);
                                    float optDouble4 = (float) jSONObject2.optDouble("time");
                                    String optString6 = jSONObject2.optString("type");
                                    String optString7 = jSONObject2.optString("eventType");
                                    String optString8 = jSONObject2.optString("action");
                                    String optString9 = jSONObject2.optString("name");
                                    JSONArray optJSONArray3 = jSONObject2.optJSONArray("linkIds");
                                    ArrayList arrayList8 = new ArrayList();
                                    int length4 = optJSONArray3.length();
                                    for (int i10 = 0; i10 < length4; i10++) {
                                        arrayList8.add(Integer.valueOf(optJSONArray3.optInt(i10)));
                                    }
                                    String optString10 = jSONObject2.optString(AMap.CUSTOM);
                                    Intrinsics.checkNotNull(optString6);
                                    Intrinsics.checkNotNull(optString7);
                                    arrayList7.add(new EventKey(optDouble4, optString6, 0.0f, 0.0f, optString7, optString8, optString9, (Integer[]) arrayList8.toArray(new Integer[0]), optString10));
                                }
                                Intrinsics.checkNotNull(optString5);
                                animLine = new AnimLine(optString5, TraceConstants.INTELLIGENT_DATA_EVENT, TraceConstants.INTELLIGENT_DATA_EVENT, UniformType.Event, 0, optDouble3, (IKey[]) arrayList7.toArray(new IKey[0]), null);
                                Intrinsics.checkNotNull(optString);
                                AnimatorValue animatorValue = new AnimatorValue(i8, optString, optDouble, (AnimLine[]) arrayList.toArray(new AnimLine[0]), animLine);
                                if (hashMap == null) {
                                    hashMap.put(optString, animatorValue);
                                }
                                i3 = i2 + 1;
                                cOEParse = this;
                                jSONArray = animators;
                                length = i;
                            }
                        }
                        animLine = null;
                        Intrinsics.checkNotNull(optString);
                        AnimatorValue animatorValue2 = new AnimatorValue(i8, optString, optDouble, (AnimLine[]) arrayList.toArray(new AnimLine[0]), animLine);
                        if (hashMap == null) {
                        }
                        i3 = i2 + 1;
                        cOEParse = this;
                        jSONArray = animators;
                        length = i;
                    }
                }
                i = length;
                i2 = i3;
                i3 = i2 + 1;
                cOEParse = this;
                jSONArray = animators;
                length = i;
            }
        }
        return hashMap;
    }
}
