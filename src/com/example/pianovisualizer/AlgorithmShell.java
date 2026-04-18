package com.example.pianovisualizer;

/**
 * 预留算法对象：输入音频帧，输出88键亮度。
 */
public class AlgorithmShell {

    private static final int KEY_COUNT = 88;
    private final double[] output = new double[KEY_COUNT];

    public synchronized void pushAudio(short[] pcm, int length) {
        // TODO: 在此处接入真实算法。
        // 这里先做一个空壳实现：保持全0输出。
        for (int i = 0; i < KEY_COUNT; i++) {
            output[i] = 0.0;
        }
    }

    public synchronized double[] getKeyBrightness() {
        return output.clone();
    }
}
