package com.grahambartley.runelite.voiced.dialogue.audio;

import static com.grahambartley.runelite.voiced.dialogue.audio.TestPcm.decibels;
import static com.grahambartley.runelite.voiced.dialogue.audio.TestPcm.fadeOut;
import static com.grahambartley.runelite.voiced.dialogue.audio.TestPcm.ms;
import static com.grahambartley.runelite.voiced.dialogue.audio.TestPcm.speech;
import static com.grahambartley.runelite.voiced.dialogue.audio.TestPcm.withSilence;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class PcmCompletenessTest {

  private static final float SPOKEN_PEAK = 0.5f;

  private static final float WHISPERED_PEAK = 0.03f;

  private static Pcm pcm(float[] s) {
    return new Pcm(s, TestPcm.RATE);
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
  public void aShortLineFollowedByLongQuietNoiseIsComplete() {
    float[] line =
        withSilence(fadeOut(speech(ms(150), SPOKEN_PEAK), ms(60), decibels(-60)), ms(700));
    Random noise = new Random(404);
    for (int i = ms(150); i < line.length; i++) {
      line[i] = (float) (noise.nextGaussian() * 1e-4);
    }

    assertFalse(
        "the speech level comes from the voiced frames, not the silence that outnumbers them",
        PcmCompleteness.isTruncated(pcm(line)));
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
