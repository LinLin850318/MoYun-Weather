package com.heytap.speech.offlinetts;

/**
 * OPPO/HeyTap 离线TTS引擎 JNI 接口
 * 从 TTSAccessibilityEngine v16.0.15 提取
 * 原生库: libofflineTts.so
 */
public class TtsOfflineEngine {

    static {
        try {
            System.loadLibrary("c++_shared");
            System.loadLibrary("MNN");
            System.loadLibrary("MNN_Express");
            System.loadLibrary("bscore");
            System.loadLibrary("bsnet");
            System.loadLibrary("breeno-oai-devicetts");
            System.loadLibrary("offlineTts");
        } catch (UnsatisfiedLinkError e) {
            // 库加载失败，调用时会返回false
        }
    }

    /**
     * 初始化TTS引擎
     * @param modelPath 模型文件所在目录的绝对路径
     * @return 是否初始化成功
     */
    public native boolean initEngine(String modelPath);

    /**
     * 获取合成的音频数据（PCM格式）
     * @return PCM音频字节数组，返回null或空数组表示合成结束
     */
    public native byte[] process();

    /**
     * 释放引擎资源
     * @return 是否释放成功
     */
    public native boolean release();

    /**
     * 开始合成文本
     * @param text 要合成的文本
     * @return 是否启动成功
     */
    public native boolean startTts(String text);

    /**
     * 停止合成
     * @return 是否停止成功
     */
    public native boolean stop();
}
