package com.oplus.vfxsdk.naive.parse;

import java.io.IOException;

import android.content.Context;
import android.os.Trace;
import android.util.AttributeSet;
import android.util.Log;
import android.view.TextureView;
import com.amap.api.maps.AMap;
import com.heytap.log.consts.LogSenderConst;
import com.oplus.vfxsdk.common.COEData;
import com.oplus.vfxsdk.common.COEParse;
import com.oplus.vfxsdk.common.perf.FileStat;
import com.oplus.vfxsdk.common.perf.StatUtil;
import com.oplus.vfxsdk.naive.coe.BaseTextureView;
import com.oplus.vfxsdk.naive.coe.api.ICOEEngineListener;
import com.oplus.vfxsdk.naive.coe.engine.BaseRenderer;
import com.oplus.vfxsdk.naive.coe.engine.NativeEngine;
import com.oplus.weather.service.room.entities.AirQuality;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.io.ByteStreamsKt;
import kotlin.io.CloseableKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
/* loaded from: classes4.dex */
public class COEView extends BaseTextureView implements TextureView.SurfaceTextureListener {
    public static final String TAG = "COEView";
    private String fileName;
    private final Map<String, List<Function1>> notifiers;

    @Override // com.oplus.vfxsdk.naive.coe.BaseTextureView
    public void initRenderer() {
    }

    public final String getFileName() {
        return this.fileName;
    }

    public final void setFileName(String str) {
        this.fileName = str;
    }

    public COEView(Context context) {
        super(context);
        Intrinsics.checkNotNullParameter(context, "context");
        this.notifiers = new LinkedHashMap();
    }

    public COEView(Context context, int i) {
        super(context, i);
        Intrinsics.checkNotNullParameter(context, "context");
        this.notifiers = new LinkedHashMap();
    }

    public /* synthetic */ COEView(Context context, int i, int i2, DefaultConstructorMarker defaultConstructorMarker) {
        this(context, (i2 & 2) != 0 ? 0 : i);
    }

    public COEView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        Intrinsics.checkNotNullParameter(context, "context");
        this.notifiers = new LinkedHashMap();
    }

    public COEView(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
        Intrinsics.checkNotNullParameter(context, "context");
        this.notifiers = new LinkedHashMap();
    }

    public static /* synthetic */ COEView load$default(COEView cOEView, String str, boolean z, int i, Object obj) throws Exception {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: load");
        }
        if ((i & 2) != 0) {
            z = true;
        }
        return cOEView.load(str, z);
    }

    public final COEView load(String assetsFile, boolean isStart) throws Exception {
        FileStat fileStat;
        Intrinsics.checkNotNullParameter(assetsFile, "assetsFile");
        synchronized (this) {
            long currentTimeMillis = System.currentTimeMillis();
            InputStream open = getContext().getAssets().open(assetsFile);
            try {
                long currentTimeMillis2 = System.currentTimeMillis() - currentTimeMillis;
                Log.i("COE_LOGGER", "COEView=>load assetFile:" + assetsFile);
                Intrinsics.checkNotNull(open);
                load(open, assetsFile.endsWith(".coz"), isStart);
                String str = this.fileName;
                if (str != null && (fileStat = StatUtil.Companion.getFileStat(str)) != null) {
                    fileStat.setLoadFileOpenTime((int) currentTimeMillis2);
                    fileStat.setLoadTime((int) (System.currentTimeMillis() - currentTimeMillis));
                }
                CloseableKt.closeFinally(open, null);
            } catch (Throwable th) {
                try {
                    throw th;
                } catch (Throwable th2) {
                    CloseableKt.closeFinally(open, th);
                    throw th2;
                }
            }
        }
        return this;
    }

    public static /* synthetic */ void load$default(COEView cOEView, InputStream inputStream, boolean z, boolean z2, int i, Object obj) throws Exception {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: load");
        }
        if ((i & 4) != 0) {
            z2 = true;
        }
        cOEView.load(inputStream, z, z2);
    }

    public final void load(InputStream ins, boolean isZip, boolean isStart) throws Exception {
        Intrinsics.checkNotNullParameter(ins, "ins");
        if (getEngine() != null) {
            Trace.beginSection("COERenderer");
            long currentTimeMillis = System.currentTimeMillis();
            NativeEngine engine = getEngine();
            if (engine != null) {
                engine.resetScene();
            }
            ArrayList<BaseRenderer> layers = getLayers();
            int size = layers.size();
            int i = 0;
            while (i < size) {
                BaseRenderer baseRenderer = layers.get(i);
                i++;
                baseRenderer.onDestroy();
            }
            getLayers().clear();
            long currentTimeMillis2 = System.currentTimeMillis() - currentTimeMillis;
            COEData parse = new COEParse().parse(ByteStreamsKt.readBytes(ins), isZip);
            this.fileName = parse.getName();
            setLayers(new ArrayList<>());
            int length = parse.getLayers().length;
            for (int i2 = 0; i2 < length; i2++) {
                NativeEngine engine2 = getEngine();
                Intrinsics.checkNotNull(engine2);
                COERenderer cOERenderer = new COERenderer(engine2, getWidth(), getHeight(), getCoeEngineListener(), parse, i2, true, new LinkProxyImpl(getLayers(), new HashMap(), this.notifiers));
                getLayers().add(cOERenderer);
                NativeEngine engine3 = getEngine();
                if (engine3 != null) {
                    engine3.addCallback(cOERenderer);
                }
            }
            if (isStart) {
                start();
            }
            ICOEEngineListener coeEngineListener = getCoeEngineListener();
            if (coeEngineListener != null) {
                coeEngineListener.onLoaded();
            }
            StatUtil.Companion companion = StatUtil.Companion;
            String str = this.fileName;
            Intrinsics.checkNotNull(str);
            FileStat fileStat = companion.getFileStat(str);
            if (fileStat != null) {
                fileStat.setLoadPrepareTime((int) currentTimeMillis2);
            }
            Trace.endSection();
        }
    }

    public static /* synthetic */ COEView loadFromStorageAsync$default(COEView cOEView, String str, boolean z, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: loadFromStorageAsync");
        }
        if ((i & 2) != 0) {
            z = true;
        }
        return cOEView.loadFromStorageAsync(str, z);
    }

    public final COEView loadFromStorageAsync(final String filePath, final boolean isStart) {
        Intrinsics.checkNotNullParameter(filePath, "filePath");
        synchronized (this) {
            new Thread(new Runnable() { // from class: com.oplus.vfxsdk.naive.parse.COEView$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    COEView.loadFromStorageAsync$lambda$11$lambda$10(filePath, COEView.this, isStart);
                }
            }).start();
        }
        return this;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void loadFromStorageAsync$lambda$11$lambda$10(String filePath, COEView this$0, boolean z) {
        FileStat fileStat;
        Intrinsics.checkNotNullParameter(filePath, "$filePath");
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        long currentTimeMillis = System.currentTimeMillis();
        File file = new File(filePath);
        long currentTimeMillis2 = System.currentTimeMillis() - currentTimeMillis;
        try {
            this$0.load(new FileInputStream(file), filePath.endsWith(".coz"), z);
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        String str = this$0.fileName;
        if (str == null || (fileStat = StatUtil.Companion.getFileStat(str)) == null) {
            return;
        }
        fileStat.setLoadFileOpenTime((int) currentTimeMillis2);
        fileStat.setLoadTime((int) (System.currentTimeMillis() - currentTimeMillis));
    }

    public static /* synthetic */ COEView loadAsync$default(COEView cOEView, String str, boolean z, int i, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: loadAsync");
        }
        if ((i & 2) != 0) {
            z = true;
        }
        return cOEView.loadAsync(str, z);
    }

    public final COEView loadAsync(final String assetsFile, final boolean isStart) {
        Intrinsics.checkNotNullParameter(assetsFile, "assetsFile");
        synchronized (this) {
            new Thread(new Runnable() { // from class: com.oplus.vfxsdk.naive.parse.COEView$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    COEView.loadAsync$lambda$13$lambda$12(COEView.this, assetsFile, isStart);
                }
            }).start();
        }
        return this;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void loadAsync$lambda$13$lambda$12(COEView this$0, String assetsFile, boolean z) {
        Intrinsics.checkNotNullParameter(this$0, "this$0");
        Intrinsics.checkNotNullParameter(assetsFile, "$assetsFile");
        try {
            this$0.load(assetsFile, z);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // android.view.TextureView, android.view.View
    public void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        ArrayList<BaseRenderer> layers = getLayers();
        if (layers != null) {
            int size = layers.size();
            int i = 0;
            while (i < size) {
                BaseRenderer baseRenderer = layers.get(i);
                i++;
                baseRenderer.onSizeChanged(w, h, oldw, oldh);
            }
        }
    }

    @Override // com.oplus.vfxsdk.naive.coe.BaseTextureView
    public final COERenderer getRenderer() {
        ArrayList<BaseRenderer> layers = getLayers();
        return (COERenderer) (layers != null ? (BaseRenderer) CollectionsKt.getOrNull(layers, 0) : null);
    }

    public final COERenderer getRenderer(int index) {
        ArrayList<BaseRenderer> layers = getLayers();
        return (COERenderer) (layers != null ? (BaseRenderer) CollectionsKt.getOrNull(layers, index) : null);
    }
}
