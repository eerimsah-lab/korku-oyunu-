package com.example.korku;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

import java.util.Random;

public class Sfx {
    static final int SR = 22050;
    static final Random R = new Random();

    static void play(final byte[] data) {
        try {
            final AudioTrack t = new AudioTrack(AudioManager.STREAM_MUSIC, SR,
                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    data.length, AudioTrack.MODE_STATIC);
            t.write(data, 0, data.length);
            t.play();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                public void run() { t.release(); }
            }, data.length * 1000 / SR + 300);
        } catch (Exception e) { }
    }

    static byte[] tone(float freq, float dur, float vol, boolean sweepDown) {
        int n = (int) (SR * dur);
        byte[] d = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            float t = i / (float) SR;
            float f = sweepDown ? freq * (1f - 0.9f * t / dur) : freq;
            float env = Math.min(1f, t * 20) * Math.max(0f, 1f - t / dur);
            short s = (short) (Math.sin(2 * Math.PI * f * t) * env * vol * 32000);
            d[i * 2] = (byte) (s & 0xff);
            d[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
        }
        return d;
    }

    static byte[] noise(float dur, float vol) {
        int n = (int) (SR * dur);
        byte[] d = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            float t = i / (float) SR;
            float env = Math.max(0f, 1f - t / dur);
            short s = (short) ((R.nextFloat() * 2 - 1) * env * vol * 32000);
            d[i * 2] = (byte) (s & 0xff);
            d[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
        }
        return d;
    }

    public static void pickup() {
        play(tone(660, 0.08f, 0.25f, false));
        play(tone(990, 0.12f, 0.25f, false));
    }

    public static void scare() {
        play(noise(1.2f, 0.9f));
        play(tone(900, 1.1f, 0.5f, true));
    }

    public static void step() {
        play(noise(0.08f, 0.12f));
    }

    public static void door() {
        play(noise(0.4f, 0.4f));
        play(tone(90, 0.4f, 0.4f, true));
    }

    public static void heart(float v) {
        play(tone(55, 0.12f, v, false));
    }

    public static void note() {
        play(tone(440, 0.1f, 0.2f, false));
    }

    public static void drone() {
        play(tone(55, 2.5f, 0.12f, false));
        play(tone(58.3f, 2.5f, 0.1f, false));
    }
}
