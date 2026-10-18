package com.oplus.weathereffect.holographic;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class HoloOvercastConfig {
    public static float STRETCH;
    public String FIRST_FRAME_PATH;
    public String VIDEO_PATH;
    public final int NUM_FRAMES = 56;
    public final int NUM_PACK_ROWS = 1;
    public final int NUM_PACK_COLS = 1;
    public final int CLOUD_TEXTURE_WIDTH = 430;
    public final int CLOUD_TEXTURE_HEIGHT = 448;

    public HoloOvercastConfig() {
        STRETCH = 1.4883721f;
        this.VIDEO_PATH = "holographic/thunder-0906-1430_448_56_flipbg__veryslow_265_yuv420p10le.mp4";
        this.FIRST_FRAME_PATH = "holographic/thunder_pack_000_flipbg.png";
    }
}
