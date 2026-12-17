package com.grahambartley.runelite.voiced.dialogue.speech;

import com.grahambartley.runelite.voiced.dialogue.audio.Pcm;
import com.grahambartley.runelite.voiced.dialogue.profile.Emotion;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

class FakeBackend extends TestBackend {
  final List<String> requests = new ArrayList<>();
  volatile boolean throttled;

  FakeBackend(EnumSet<Emotion> supported) {
    this("cloud-openrouter", supported);
  }

  FakeBackend(String id, EnumSet<Emotion> supported) {
    super(id, supported);
  }

  @Override
  public boolean isThrottled() {
    return throttled;
  }

  @Override
  public Pcm synthesize(SynthesisRequest request) {
    requests.add(request.voice().key() + "|" + request.emotion() + "|" + request.text());
    return new Pcm(new float[] {0.1f, -0.1f}, 24_000);
  }
}
