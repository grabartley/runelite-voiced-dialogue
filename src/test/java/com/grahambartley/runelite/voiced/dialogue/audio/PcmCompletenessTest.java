package com.grahambartley.runelite.voiced.dialogue.audio;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class PcmCompletenessTest {

  private static final int RATE = 24_000;

  private static final double VOICE_HZ = 140.0;

  private static final double SYLLABLE_HZ = 4.0;

  private static final float SPOKEN_PEAK = 0.5f;

  private static final float WHISPERED_PEAK = 0.03f;

  private static int ms(int millis) {
    return millis * RATE / 1000;
  }

  private static float[] speech(int length, float peak) {
    float[] s = new float[length];
    for (int i = 0; i < length; i++) {
      double t = i / (double) RATE;
      double syllable = 0.6 + 0.4 * Math.abs(Math.sin(Math.PI * SYLLABLE_HZ * t));
      s[i] = (float) (peak * syllable * Math.sin(2 * Math.PI * VOICE_HZ * t));
    }
    return s;
  }

  private static float[] fadeOut(float[] s, int fadeLength, double endGain) {
    float[] faded = Arrays.copyOf(s, s.length);
    int start = s.length - fadeLength;
    for (int i = start; i < s.length; i++) {
      double progress = (i - start + 1) / (double) fadeLength;
      faded[i] *= (float) Math.pow(endGain, progress);
    }
    return faded;
  }

  private static float[] withSilence(float[] s, int silence) {
    return Arrays.copyOf(s, s.length + silence);
  }

  private static Pcm pcm(float[] s) {
    return new Pcm(s, RATE);
  }

  private static double decibels(double db) {
    return Math.pow(10.0, db / 20.0);
  }

  @Test
  public void aLineThatFadesOutIntoThirtyMillisecondsOfSilenceIsComplete() {
    float[] line = fadeOut(speech(ms(2_000), SPOKEN_PEAK), ms(150), decibels(-60));

    assertFalse(PcmCompleteness.isTruncated(pcm(withSilence(line, ms(30)))));
  }

  @Test
  public void aLineThatFadesOutWithNoSilenceAfterItIsComplete() {
    float[] line = fadeOut(speech(ms(2_000), SPOKEN_PEAK), ms(150), decibels(-35));

    assertFalse(
        "an AI Studio ending fades right to the last sample with no silence",
        PcmCompleteness.isTruncated(pcm(line)));
  }

  @Test
  public void aLineThatEndsInLongSilenceIsComplete() {
    float[] line = fadeOut(speech(ms(2_000), SPOKEN_PEAK), ms(150), decibels(-60));

    assertFalse(
        "a Vertex ending carries hundreds of milliseconds of silence",
        PcmCompleteness.isTruncated(pcm(withSilence(line, ms(350)))));
  }

  @Test
  public void aLineThatStopsMidWordIsTruncated() {
    assertTrue(PcmCompleteness.isTruncated(pcm(speech(ms(2_000), SPOKEN_PEAK))));
  }

  @Test
  public void aLineCutPartWayDownAFadeIsTruncated() {
    float[] line = fadeOut(speech(ms(2_000), SPOKEN_PEAK), ms(150), decibels(-10));

    assertTrue(PcmCompleteness.isTruncated(pcm(line)));
  }

  @Test
  public void theEndingIsJudgedAgainstTheLinesOwnSpeechLevel() {
    float[] whisperCutMidWord = speech(ms(2_000), WHISPERED_PEAK);
    float[] whisperFadedOut = fadeOut(speech(ms(2_000), WHISPERED_PEAK), ms(150), decibels(-40));

    assertTrue(
        "a whispered line cut mid-word is still loud for a whisper",
        PcmCompleteness.isTruncated(pcm(whisperCutMidWord)));
    assertFalse(
        "and a whispered line that fades out is complete",
        PcmCompleteness.isTruncated(pcm(whisperFadedOut)));
  }

  @Test
  public void anEndingJustQuieterThanTheLimitIsCompleteAndJustLouderIsTruncated() {
    assertFalse(PcmCompleteness.isTruncated(pcm(steadyLineEndingAt(decibels(-26)))));
    assertTrue(PcmCompleteness.isTruncated(pcm(steadyLineEndingAt(decibels(-24)))));
  }

  private static float[] steadyLineEndingAt(double endingGain) {
    float[] s = new float[ms(2_000) + ms(10)];
    for (int i = 0; i < s.length; i++) {
      float level = i < ms(2_000) ? SPOKEN_PEAK : (float) (SPOKEN_PEAK * endingGain);
      s[i] = i % 2 == 0 ? level : -level;
    }
    return s;
  }

  @Test
  public void aClipTooShortToJudgeIsLeftAlone() {
    assertFalse(PcmCompleteness.isTruncated(pcm(speech(ms(400), SPOKEN_PEAK))));
  }

  @Test
  public void aSilentClipIsNotFlagged() {
    assertFalse(PcmCompleteness.isTruncated(pcm(new float[ms(2_000)])));
  }

  @Test
  public void emptyAudioIsNotFlagged() {
    assertFalse(PcmCompleteness.isTruncated(pcm(new float[0])));
  }

  @Test
  public void nonPositiveRateIsNotFlagged() {
    assertFalse(PcmCompleteness.isTruncated(new Pcm(speech(ms(2_000), SPOKEN_PEAK), 0)));
  }
}
