package com.pelograph;

import java.util.ArrayList;
import java.util.List;

/** Session math has no Android dependencies. Missing metrics are NaN, never zero. */
public final class Session {
  public static final double[] POWER = {.55, .75, .90, 1.05, 1.20, 1.50};
  public static final double[] HEART = {.65, .75, .85, .95};

  public static final class Point {
    public final double time;
    public final double[] values, averages;

    Point(double t, double[] v, double[] a) {
      time = t;
      values = v.clone();
      averages = a.clone();
    }
  }

  public final List<Point> points = new ArrayList<>();
  public final double[] integral = new double[4],
      validSeconds = new double[4],
      max = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
  public final double[] powerSeconds = new double[7], heartSeconds = new double[5];
  public final double ftp, maxHr;
  public boolean running = true;
  public double duration;
  private double lastTime = Double.NaN;
  private double[] previous;

  public Session(double ftp, double maxHr) {
    this.ftp = ftp;
    this.maxHr = maxHr;
  }

  public static int zone(double value, double base, double[] bounds) {
    if (!Double.isFinite(value) || !Double.isFinite(base) || base <= 0) return -1;
    int i = 0;
    while (i < bounds.length && value > base * bounds[i]) i++;
    return i;
  }

  private void integrate(double t) {
    if (previous != null) {
      double dt = Math.max(0, Math.min(t - lastTime, 3));
      for (int i = 0; i < 4; i++)
        if (Double.isFinite(previous[i])) {
          integral[i] += previous[i] * dt;
          validSeconds[i] += dt;
        }
      int p = zone(previous[0], ftp, POWER), h = zone(previous[1], maxHr, HEART);
      if (p >= 0) powerSeconds[p] += dt;
      if (h >= 0) heartSeconds[h] += dt;
    }
  }

  public void add(double t, double[] values) {
    if (!running) return;
    integrate(t);
    duration = t;
    for (int i = 0; i < 4; i++)
      if (Double.isFinite(values[i]))
        max[i] = Double.isNaN(max[i]) ? values[i] : Math.max(max[i], values[i]);
    double[] avg = new double[4];
    for (int i = 0; i < 4; i++) avg[i] = average(i);
    points.add(new Point(t, values, avg));
    previous = values.clone();
    lastTime = t;
  }

  public void stop(double t) {
    if (!running) return;
    integrate(t);
    duration = t;
    running = false;
  }

  public double average(int i) {
    return validSeconds[i] > 0 ? integral[i] / validSeconds[i] : Double.NaN;
  }
}
