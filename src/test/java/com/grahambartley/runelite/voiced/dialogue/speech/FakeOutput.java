package com.grahambartley.runelite.voiced.dialogue.speech;

import com.grahambartley.runelite.voiced.dialogue.audio.AudioOutput;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class FakeOutput implements AudioOutput {
  volatile int streamCalls;
  volatile int stopCalls;
  volatile int lastVolume = -1;
  volatile float[] lastSamples;

  volatile int beginStreamCalls;
  volatile int endStreamCalls;
  volatile int lastStreamVolume = -1;
  final List<float[]> streamedChunks = Collections.synchronizedList(new ArrayList<>());

  final List<Integer> volumeChanges = Collections.synchronizedList(new ArrayList<>());

  @Override
  public void stream(float[] samples, int sampleRate, int volumePercent) {
    streamCalls++;
    lastVolume = volumePercent;
    lastSamples = samples;
  }

  @Override
  public void setVolume(int volumePercent) {
    volumeChanges.add(volumePercent);
  }

  @Override
  public AudioStream beginStream(int volumePercent) {
    beginStreamCalls++;
    lastStreamVolume = volumePercent;
    return new AudioStream() {
      @Override
      public void write(float[] samples, int sampleRate) {
        streamedChunks.add(samples);
      }

      @Override
      public void end() {
        endStreamCalls++;
      }
    };
  }

  @Override
  public void stop() {
    stopCalls++;
  }

  @Override
  public void close() {}
}
