package com.oplus.weathereffect.holographic.decoder;

import android.content.res.AssetFileDescriptor;
import android.media.MediaCodec;
import android.media.MediaCrypto;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.os.Build;
import java.io.IOException;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class FrameExtractor implements Runnable {
    public VideoFrameExtractor listener;
    public AssetFileDescriptor mAfd;
    public int mPixelDataType;
    public int mPixelFormat;
    public boolean isTerminated = false;
    public int size = 1;
    public int frameCount = Integer.MAX_VALUE;
    public int SDK_VERSION_INT = Build.VERSION.SDK_INT;
    public boolean verbose = false;
    public boolean isPortrait = false;
    public int savedFrameWidth = 0;
    public int savedFrameHeight = 0;
    public final int MAX_RESOLUTION = 2000;

    public FrameExtractor(VideoFrameExtractor videoFrameExtractor, int i, int i2, AssetFileDescriptor assetFileDescriptor) {
        this.listener = videoFrameExtractor;
        this.mPixelFormat = i;
        this.mPixelDataType = i2;
        this.mAfd = assetFileDescriptor;
    }

    /* JADX WARN: Removed duplicated region for block: B:22:0x008d  */
    /* JADX WARN: Removed duplicated region for block: B:46:0x00ab A[Catch: all -> 0x0054, TryCatch #2 {all -> 0x0054, blocks: (B:6:0x0009, B:8:0x0024, B:10:0x004f, B:11:0x0059, B:20:0x0085, B:23:0x008f, B:24:0x00b3, B:45:0x00a2, B:46:0x00ab, B:48:0x006c, B:50:0x0071, B:51:0x0076, B:53:0x00e9, B:54:0x0101), top: B:5:0x0009 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public void extractFrames() throws IOException {
        MediaExtractor extractor = null;
        MediaCodec codec = null;
        CodecOutputSurface outputSurface = null;
        System.currentTimeMillis();
        try {
            extractor = new MediaExtractor();
            extractor.setDataSource(this.mAfd.getFileDescriptor(), this.mAfd.getStartOffset(), this.mAfd.getLength());
            int track = selectTrack(extractor);
            if (track < 0) {
                throw new IOException("No video track found in " + this.mAfd);
            }
            extractor.selectTrack(track);
            MediaFormat format = extractor.getTrackFormat(track);
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            retriever.setDataSource(this.mAfd.getFileDescriptor(), this.mAfd.getStartOffset(), this.mAfd.getLength());
            int rotation;
            try {
                String metadata = retriever.extractMetadata(24);
                rotation = metadata != null ? Integer.parseInt(metadata) : 90;
            } catch (NumberFormatException e) {
                rotation = 90;
            }
            int height = format.getInteger("height");
            int width = format.getInteger("width");
            if (height > 2000 || width > 2000) {
                float ratio = height / (float) width;
                if (height > width) {
                    width = (int) (2000 / ratio);
                    height = 2000;
                } else {
                    height = (int) (ratio * 2000);
                    width = 2000;
                }
            }
            this.isPortrait = (rotation == 90 || rotation == 270);
            if (this.SDK_VERSION_INT >= 21 && this.isPortrait) {
                this.savedFrameHeight = Math.max(width, height) / this.size;
                this.savedFrameWidth = Math.min(width, height) / this.size;
            } else {
                this.savedFrameHeight = height / this.size;
                this.savedFrameWidth = width / this.size;
            }
            outputSurface = new CodecOutputSurface(this.savedFrameWidth, this.savedFrameHeight, this.isPortrait);
            String mime = format.getString("mime");
            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(format, outputSurface.getSurface(), (MediaCrypto) null, 0);
            codec.start();
            doExtract(extractor, track, codec, outputSurface);
            outputSurface.release();
            outputSurface = null;
            codec.stop();
            codec.release();
            codec = null;
            extractor.release();
            extractor = null;
        } catch (Throwable t) {
            if (outputSurface != null) {
                outputSurface.release();
            }
            if (codec != null) {
                try { codec.stop(); } catch (Exception ignored) { }
                codec.release();
            }
            if (extractor != null) {
                extractor.release();
            }
            throw t;
        }
    }

    public final int selectTrack(MediaExtractor mediaExtractor) {
        int trackCount = mediaExtractor.getTrackCount();
        for (int i = 0; i < trackCount; i++) {
            if (mediaExtractor.getTrackFormat(i).getString("mime").startsWith("video/")) {
                return i;
            }
        }
        return -1;
    }

    public void doExtract(MediaExtractor mediaExtractor, int i, MediaCodec mediaCodec, CodecOutputSurface codecOutputSurface) {
        long j = 0;
        boolean z;
        MediaCodec mediaCodec2;
        long j2;
        long j3;
        MediaCodec mediaCodec3 = mediaCodec;
        CodecOutputSurface codecOutputSurface2 = codecOutputSurface;
        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
        int i2 = 0;
        long j4 = 0;
        boolean z2 = false;
        boolean z3 = false;
        int i3 = 0;
        while (!z2 && !this.isTerminated && !Thread.currentThread().isInterrupted()) {
            if (z3) {
                j = j4;
                z = true;
            } else {
                int dequeueInputBuffer = mediaCodec3.dequeueInputBuffer(2500L);
                if (dequeueInputBuffer >= 0) {
                    int readSampleData = mediaExtractor.readSampleData(mediaCodec3.getInputBuffer(dequeueInputBuffer), i2);
                    if (readSampleData < 0) {
                        j = j4;
                        j2 = 10000;
                        mediaCodec3.queueInputBuffer(dequeueInputBuffer, 0, 0, 0L, 4);
                        mediaCodec2 = mediaCodec;
                        z = true;
                        z3 = true;
                        j3 = j;
                        if (z2) {
                            codecOutputSurface2 = codecOutputSurface;
                            j4 = j3;
                            mediaCodec3 = mediaCodec2;
                            i2 = 0;
                        } else {
                            int dequeueOutputBuffer = mediaCodec2.dequeueOutputBuffer(bufferInfo, j2);
                            if (dequeueOutputBuffer != -1 && dequeueOutputBuffer != -3) {
                                if (dequeueOutputBuffer == -2) {
                                    mediaCodec2.getOutputFormat();
                                } else if (dequeueOutputBuffer >= 0) {
                                    if ((bufferInfo.flags & 4) != 0) {
                                        z2 = z;
                                    }
                                    boolean z4 = bufferInfo.size != 0 ? z : false;
                                    mediaCodec2.releaseOutputBuffer(dequeueOutputBuffer, z4);
                                    if (z4) {
                                        codecOutputSurface2.awaitNewImage();
                                        if (this.isPortrait) {
                                            i2 = 0;
                                            codecOutputSurface2.drawImage(false);
                                        } else {
                                            i2 = 0;
                                            codecOutputSurface2.drawImage(z);
                                        }
                                        int i4 = i3;
                                        this.listener.onCurrentFrameExtracted(codecOutputSurface2.retrieveFrame(i4, j3, this.mPixelFormat, this.mPixelDataType));
                                        i3 = i4 + 1;
                                        codecOutputSurface2 = codecOutputSurface;
                                        j4 = j3;
                                        mediaCodec3 = mediaCodec2;
                                    }
                                }
                            }
                            i2 = 0;
                            codecOutputSurface2 = codecOutputSurface;
                            j4 = j3;
                            mediaCodec3 = mediaCodec2;
                        }
                    } else {
                        j2 = 10000;
                        z = true;
                        mediaExtractor.getSampleTrackIndex();
                        long sampleTime = mediaExtractor.getSampleTime();
                        mediaCodec.queueInputBuffer(dequeueInputBuffer, 0, readSampleData, sampleTime, 0);
                        mediaCodec2 = mediaCodec;
                        mediaExtractor.advance();
                        j3 = sampleTime;
                        if (z2) {
                        }
                    }
                } else {
                    j = j4;
                    z = true;
                }
            }
            mediaCodec2 = mediaCodec3;
            j2 = 10000;
            j3 = j;
            if (z2) {
            }
        }
        if (Thread.currentThread().isInterrupted()) {
            VideoFrameExtractor videoFrameExtractor = this.listener;
            if (videoFrameExtractor.mDisposedBitmaps) {
                return;
            }
            videoFrameExtractor.deleteBitmaps();
        }
    }


    @Override // java.lang.Runnable
    public void run() {
        try {
            extractFrames();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
