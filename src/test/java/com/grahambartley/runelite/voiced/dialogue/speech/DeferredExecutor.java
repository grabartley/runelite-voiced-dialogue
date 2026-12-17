package com.grahambartley.runelite.voiced.dialogue.speech;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

final class DeferredExecutor implements Executor {
  final List<Runnable> tasks = new ArrayList<>();

  @Override
  public void execute(Runnable command) {
    tasks.add(command);
  }

  void runAll() {
    List<Runnable> snapshot = new ArrayList<>(tasks);
    tasks.clear();
    for (Runnable r : snapshot) {
      r.run();
    }
  }

  void drain() {
    while (!tasks.isEmpty()) {
      runAll();
    }
  }
}
