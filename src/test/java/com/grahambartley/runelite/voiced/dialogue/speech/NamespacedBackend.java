package com.grahambartley.runelite.voiced.dialogue.speech;

import com.grahambartley.runelite.voiced.dialogue.profile.Emotion;
import java.util.EnumSet;

class NamespacedBackend extends FakeBackend {
  private final String namespace;

  NamespacedBackend(String id, String namespace) {
    super(id, EnumSet.allOf(Emotion.class));
    this.namespace = namespace;
  }

  @Override
  public String cacheNamespace() {
    return namespace;
  }
}
