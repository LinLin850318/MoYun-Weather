package com.oplusos.gdxlite.utils;

import android.content.res.AssetManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Environment;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public abstract class FileUtil {
    public static AssetManager mAssets;

    public static void init(AssetManager assetManager) {
        mAssets = assetManager;
    }

    public static InputStream internal(String str) {
        AssetManager assetManager = mAssets;
        if (assetManager == null) {
            throw new GdxRuntimeException("FileUtil have not init.");
        }
        try {
            return assetManager.open(str);
        } catch (IOException e) {
            throw new GdxRuntimeException("Error reading internal file: " + e);
        }
    }

    public static String internalText(String str) {
        StringBuilder sb = new StringBuilder();
        try {
            InputStream internal = internal(str);
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(internal));
            while (true) {
                String readLine = bufferedReader.readLine();
                if (readLine == null) {
                    break;
                }
                sb.append(readLine);
                sb.append(',');
            }
            internal.close();
        } catch (Resources.NotFoundException e) {
            throw new GdxRuntimeException("Asset not found: " + str, e);
        } catch (IOException e2) {
            Log.e("FileUtil", "internal: ", e2);
        }
        return sb.toString();
    }

    public static Bitmap internalBitmap(String str) {
        Bitmap bitmap = null;
        try {
            InputStream internal = internal(str);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            bitmap = BitmapFactory.decodeStream(internal, null, options);
            internal.close();
            return bitmap;
        } catch (IOException e) {
            Log.e("FileUtil", "loadBitmapFromAssets: ", e);
            return bitmap;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:16:0x0037, code lost:
    
        if (r6 == null) goto L20;
     */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:21:0x003d A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r6v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r6v11 */
    /* JADX WARN: Type inference failed for: r6v12 */
    /* JADX WARN: Type inference failed for: r6v2 */
    /* JADX WARN: Type inference failed for: r6v4, types: [java.io.InputStream] */
    /* JADX WARN: Type inference failed for: r6v6 */
    /* JADX WARN: Type inference failed for: r6v8, types: [java.io.InputStream] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public static Bitmap externalBitmap(String path) {
        FileInputStream stream = null;
        Bitmap result = null;
        try {
            File file = new File(Environment.getExternalStorageDirectory(), path);
            stream = new FileInputStream(file);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            result = BitmapFactory.decodeStream(stream, null, opts);
        } catch (Throwable t) {
            Log.e("FileUtil", "loadBitmapFromSdcard: ", t);
        } finally {
            if (stream != null) {
                try { stream.close(); } catch (IOException ignored) { }
            }
        }
        return result;
    }

    public static AssetManager getAssetManager() {
        return mAssets;
    }
}
