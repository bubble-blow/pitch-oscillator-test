package com.example.pianovisualizer;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Build;

/**
 * 使用 UNPROCESSED 通道进行连续录音；每帧回调PCM数据。
 */
public class UnprocessedAudioLoop {

    public interface FrameListener {
        void onFrame(short[] data, int length);
    }

    private static final int SAMPLE_RATE = 48000;
    private static final int CHANNEL_MASK = AudioFormat.CHANNEL_IN_MONO;
    private static final int ENCODING = AudioFormat.ENCODING_PCM_16BIT;
    private static final int FRAME_SAMPLES = 960;

    private final FrameListener frameListener;

    private AudioRecord audioRecord;
    private Thread worker;
    private volatile boolean running;

    public UnprocessedAudioLoop(FrameListener frameListener) {
        this.frameListener = frameListener;
    }

    public void start() {
        if (running) {
            return;
        }

        int minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_MASK, ENCODING);
        if (minBuffer <= 0) {
            minBuffer = SAMPLE_RATE;
        }
        int bufferSize = Math.max(minBuffer, 4096);

        AudioFormat format = new AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(ENCODING)
                .setChannelMask(CHANNEL_MASK)
                .build();

        AudioRecord.Builder builder = new AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setAudioSource(MediaRecorder.AudioSource.UNPROCESSED);
        } else {
            builder.setAudioSource(MediaRecorder.AudioSource.MIC);
        }

        audioRecord = builder.build();
        if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
            releaseRecord();
            return;
        }

        running = true;
        audioRecord.startRecording();

        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                loopRead();
            }
        }, "audio-unprocessed-loop");
        worker.start();
    }

    public void stop() {
        running = false;
        if (worker != null) {
            try {
                worker.join(300);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            worker = null;
        }
        releaseRecord();
    }

    private void loopRead() {
        short[] buffer = new short[FRAME_SAMPLES];
        while (running && audioRecord != null) {
            int read = audioRecord.read(buffer, 0, FRAME_SAMPLES);
            if (read > 0 && frameListener != null) {
                frameListener.onFrame(buffer, read);
            }
        }
    }

    private void releaseRecord() {
        if (audioRecord != null) {
            try {
                audioRecord.stop();
            } catch (IllegalStateException ignored) {
                // ignore
            }
            audioRecord.release();
            audioRecord = null;
        }
    }
}
