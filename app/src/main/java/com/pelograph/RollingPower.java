package com.pelograph;

import java.util.ArrayDeque;

/** Display-only mean of received power samples in the last three seconds. */
public final class RollingPower {
  private final ArrayDeque<double[]> samples = new ArrayDeque<>();

  public void clear() {
    samples.clear();
  }

  public void add(long timeMillis, double watts) {
    if (Double.isFinite(watts)) samples.addLast(new double[] {timeMillis, watts});
    else clear();
    prune(timeMillis);
  }

  private void prune(long now) {
    while (!samples.isEmpty() && samples.peekFirst()[0] <= now - 3000) samples.removeFirst();
  }

  public double average(long now) {
    prune(now);
    if (samples.isEmpty()) return Double.NaN;
    double sum = 0;
    for (double[] sample : samples) sum += sample[1];
    return sum / samples.size();
  }
}
