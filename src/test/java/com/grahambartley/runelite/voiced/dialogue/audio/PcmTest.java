package com.grahambartley.runelite.voiced.dialogue.audio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PcmTest {

  @Test
  public void aClipIsCacheableByDefault() {
    assertTrue(new Pcm(new float[] {0.1f}, 24_000).isCacheable());
  }

  @Test
  public void anUncacheableCopyKeepsTheSameAudio() {
    float[] samples = {0.1f, -0.2f};
    Pcm original = new Pcm(samples, 24_000);

    Pcm copy = original.uncacheable();

    assertFalse(copy.isCacheable());
    assertSame(samples, copy.getSamples());
    assertEquals(24_000, copy.getSampleRate());
    assertTrue("the original is untouched", original.isCacheable());
  }
}
