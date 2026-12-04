package com.pelograph;

/** Independent sensor freshness: HR updates must not refresh stale bike readings. */
public final class LiveMetrics {
  private double[] bike = missing();
  private long bikeTime = -1, heartTime = -1;
  private double heartRate = Double.NaN;

  private static double[] missing() {
    return new double[] {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
  }

  public void clear() {
    bike = missing();
    bikeTime = heartTime = -1;
    heartRate = Double.NaN;
  }

  public void bike(long now, double[] values) {
    bike = values.clone();
    bikeTime = now;
    if (Double.isFinite(values[1])) heartRate(now, values[1]);
  }

  public void heartRate(long now, double bpm) {
    heartTime = now;
    heartRate = bpm;
  }

  public double[] values(long now) {
    double[] result = bikeTime >= 0 && now - bikeTime < 3000 ? bike.clone() : missing();
    result[1] = heartTime >= 0 && now - heartTime < 3000 ? heartRate : Double.NaN;
    return result;
  }
}
