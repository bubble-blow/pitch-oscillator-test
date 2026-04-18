package com.example.pianovisualizer;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public class MainActivity extends Activity {

    private static final int REQ_RECORD_AUDIO = 1001;

    private PianoKeyboardView pianoKeyboardView;
    private final AlgorithmShell algorithmShell = new AlgorithmShell();
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    private UnprocessedAudioLoop audioLoop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        pianoKeyboardView = (PianoKeyboardView) findViewById(R.id.piano_view);

        audioLoop = new UnprocessedAudioLoop(new UnprocessedAudioLoop.FrameListener() {
            @Override
            public void onFrame(short[] data, int length) {
                algorithmShell.pushAudio(data, length);
                final double[] values = algorithmShell.getKeyBrightness();
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        pianoKeyboardView.setBrightness(values);
                    }
                });
            }
        });

        ensureAudioPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasAudioPermission()) {
            audioLoop.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        audioLoop.stop();
    }

    private void ensureAudioPermission() {
        if (!hasAudioPermission() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
        }
    }

    private boolean hasAudioPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                audioLoop.start();
            }
        }
    }
}
