package com.grahambartley.runelite.voiced.dialogue.speech;

import com.grahambartley.runelite.voiced.dialogue.profile.Emotion;
import java.util.EnumSet;

abstract class TestBackend implements SynthesisBackend {
  private final String id;
  private final EnumSet<Emotion> supported;

  TestBackend() {
    this("cloud-openrouter", EnumSet.of(Emotion.NEUTRAL));
  }

  TestBackend(String id, EnumSet<Emotion> supported) {
    this.id = id;
    this.supported = supported;
  }

  @Override
  public String id() {
    return id;
  }

  @Override
  public boolean isAvailable() {
    return true;
  }

  @Override
  public EnumSet<Emotion> supportedEmotions() {
    return supported;
  }
}
