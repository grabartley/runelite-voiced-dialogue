package com.grahambartley.runelite.voiced.dialogue.audio;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

public final class TestPcm {

  private static final int SINE_PERIOD = 20;

  public static final int RATE = 24_000;

  private static final double VOICE_HZ = 140.0;

  private static final double SYLLABLE_HZ = 4.0;

  private TestPcm() {}

  public static byte[] raw(short[] samples) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    for (short s : samples) {
      out.write(s & 0xff);
      out.write((s >> 8) & 0xff);
    }
    return out.toByteArray();
  }

  public static float[] sine(float amplitude, int samples) {
    float[] out = new float[samples];
    for (int i = 0; i < samples; i++) {
      out[i] = (float) (amplitude * Math.sin(2 * Math.PI * i / SINE_PERIOD));
    }
    return out;
  }

  public static int ms(int millis) {
    return millis * RATE / 1000;
  }

  public static float[] speech(int length, float peak) {
    float[] s = new float[length];
    for (int i = 0; i < length; i++) {
      double t = i / (double) RATE;
      double syllable = 0.6 + 0.4 * Math.abs(Math.sin(Math.PI * SYLLABLE_HZ * t));
      s[i] = (float) (peak * syllable * Math.sin(2 * Math.PI * VOICE_HZ * t));
    }
    return s;
  }

  public static float[] fadeOut(float[] s, int fadeLength, double endGain) {
    float[] faded = Arrays.copyOf(s, s.length);
    int start = s.length - fadeLength;
    for (int i = start; i < s.length; i++) {
      double progress = (i - start + 1) / (double) fadeLength;
      faded[i] *= (float) Math.pow(endGain, progress);
    }
    return faded;
  }

  public static float[] withSilence(float[] s, int silence) {
    return Arrays.copyOf(s, s.length + silence);
  }

  public static double decibels(double db) {
    return Math.pow(10.0, db / 20.0);
  }

  public static short[] toShorts(float[] samples) {
    short[] out = new short[samples.length];
    for (int i = 0; i < samples.length; i++) {
      out[i] = (short) Math.round(samples[i] * Short.MAX_VALUE);
    }
    return out;
  }

  public static float rms(float[] samples) {
    double energy = 0;
    for (float s : samples) {
      energy += (double) s * s;
    }
    return (float) Math.sqrt(energy / samples.length);
  }

  public static float peak(float[] samples) {
    float peak = 0f;
    for (float s : samples) {
      peak = Math.max(peak, Math.abs(s));
    }
    return peak;
  }

  public static int peak16(byte[] pcm) {
    int peak = 0;
    for (int i = 0; i + 1 < pcm.length; i += 2) {
      short s = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8));
      peak = Math.max(peak, Math.abs(s));
    }
    return peak;
  }
}
