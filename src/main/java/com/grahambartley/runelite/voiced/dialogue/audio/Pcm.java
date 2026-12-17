package com.grahambartley.runelite.voiced.dialogue.audio;

public final class Pcm {
  private final float[] samples;
  private final int sampleRate;
  private final boolean cacheable;

  public Pcm(float[] samples, int sampleRate) {
    this(samples, sampleRate, true);
  }

  private Pcm(float[] samples, int sampleRate, boolean cacheable) {
    this.samples = samples;
    this.sampleRate = sampleRate;
    this.cacheable = cacheable;
  }

  public Pcm uncacheable() {
    return new Pcm(samples, sampleRate, false);
  }

  public float[] getSamples() {
    return samples;
  }

  public int getSampleRate() {
    return sampleRate;
  }

  public boolean isCacheable() {
    return cacheable;
  }
}
