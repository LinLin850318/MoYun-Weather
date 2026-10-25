package com.oplus.vfxsdk.common;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes4.dex */
public abstract class AssetsLoad {
    public static final Companion Companion = new Companion(null);

    /* loaded from: classes4.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        public Companion() {
        }

        public final Bitmap loadBitmap(Context context, String fileName) {
            Intrinsics.checkNotNullParameter(context, "context");
            Intrinsics.checkNotNullParameter(fileName, "fileName");
            try {
                InputStream open = context.getAssets().open(fileName);
                Bitmap decodeStream = BitmapFactory.decodeStream(open);
                open.close();
                return decodeStream;
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        public final ByteBuffer readAssetToByteBuffer(Context context, String assetFileName) {
            Intrinsics.checkNotNullParameter(context, "context");
            Intrinsics.checkNotNullParameter(assetFileName, "assetFileName");
            try {
                InputStream open = context.getAssets().open(assetFileName);
                ReadableByteChannel newChannel = Channels.newChannel(open);
                ByteBuffer allocateDirect = ByteBuffer.allocateDirect(open.available());
                newChannel.read(allocateDirect);
                allocateDirect.flip();
                newChannel.close();
                open.close();
                return allocateDirect;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
    }
}
