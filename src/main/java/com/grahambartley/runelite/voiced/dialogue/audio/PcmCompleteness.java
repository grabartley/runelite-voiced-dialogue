package com.grahambartley.runelite.voiced.dialogue.audio;

import java.util.Arrays;

public final class PcmCompleteness {

  private static final int MIN_JUDGED_MS = 500;

  private static final int SPEECH_FRAME_MS = 20;

  private static final double SPEECH_LEVEL_PERCENTILE = 0.8;

  private static final double VOICED_FRAME_DB_BELOW_LOUDEST = -40.0;

  private static final int ENDING_MS = 3;

  private static final double MAX_ENDING_DB_BELOW_SPEECH = -25.0;

  private static final double MAX_ENDING_TO_SPEECH_RATIO =
      decibelsToRatio(MAX_ENDING_DB_BELOW_SPEECH);

  private PcmCompleteness() {}

  public static boolean isTruncated(Pcm pcm) {
    int rate = pcm.getSampleRate();
    if (rate <= 0) {
      return false;
    }
    float[] samples = pcm.getSamples();
    if (samples.length < msToSamples(MIN_JUDGED_MS, rate)) {
      return false;
    }
    double speechLevel = speechLevel(samples, msToSamples(SPEECH_FRAME_MS, rate));
    if (speechLevel <= 0) {
      return false;
    }
    int ending = msToSamples(ENDING_MS, rate);
    double endingLevel = rms(samples, samples.length - ending, ending);
    return endingLevel > speechLevel * MAX_ENDING_TO_SPEECH_RATIO;
  }

  private static double speechLevel(float[] samples, int frame) {
    double[] frames = new double[samples.length / frame];
    for (int i = 0; i < frames.length; i++) {
      frames[i] = rms(samples, i * frame, frame);
    }
    Arrays.sort(frames);
    double voicedFloor = frames[frames.length - 1] * decibelsToRatio(VOICED_FRAME_DB_BELOW_LOUDEST);
    int firstVoiced = 0;
    while (frames[firstVoiced] < voicedFloor) {
      firstVoiced++;
    }
    double[] levels = Arrays.copyOfRange(frames, firstVoiced, frames.length);
    double position = SPEECH_LEVEL_PERCENTILE * (levels.length - 1);
    int below = (int) position;
    int above = Math.min(below + 1, levels.length - 1);
    return levels[below] + (levels[above] - levels[below]) * (position - below);
  }

  private static double rms(float[] samples, int from, int length) {
    double sum = 0;
    for (int i = from; i < from + length; i++) {
      sum += samples[i] * samples[i];
    }
    return Math.sqrt(sum / length);
  }

  private static double decibelsToRatio(double decibels) {
    return Math.pow(10.0, decibels / 20.0);
  }

  private static int msToSamples(int ms, int rate) {
    return Math.round(ms / 1000f * rate);
  }
}
