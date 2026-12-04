import com.pelograph.*;
import java.io.IOException;

public class CoreTest {
  static void near(double a, double b) {
    if (!Double.isFinite(a) || !Double.isFinite(b) || Math.abs(a - b) > 1e-8)
      throw new AssertionError(a + " != " + b);
  }

  static void check(boolean b) {
    if (!b) throw new AssertionError();
  }

  public static void main(String[] args) throws Exception {
    byte[] payload = {(byte) 0x64, 2, 0, 0, (byte) 160, 0, 26, 0, (byte) 200, 0, (byte) 145};
    double[] v = DirCon.decode(payload);
    near(v[0], 200);
    near(v[1], 145);
    near(v[2], 80);
    near(v[3], 26);
    byte[] noHr = {0x64, 0, 0, 0, 0, 0, 26, 0, 0, 0};
    check(Double.isNaN(DirCon.decode(noHr)[1]));
    try {
      DirCon.decode(new byte[] {1});
      throw new AssertionError();
    } catch (IOException expected) {
    }
    near(DirCon.decodeHeartRate(new byte[] {0, 73}), 73);
    near(DirCon.decodeHeartRate(new byte[] {1, 44, 1}), 300);
    check(Double.isNaN(DirCon.decodeHeartRate(new byte[] {0, 0})));
    check(Double.isNaN(DirCon.decodeHeartRate(new byte[] {4, 73})));
    try {
      DirCon.decodeHeartRate(new byte[] {1, 44});
      throw new AssertionError();
    } catch (IOException expected) {
    }
    LiveMetrics live = new LiveMetrics();
    live.bike(0, new double[] {100, Double.NaN, 80, 25});
    live.heartRate(500, 73);
    near(live.values(1000)[1], 73);
    near(live.values(1000)[0], 100);
    live.bike(1000, new double[] {110, Double.NaN, 81, 25});
    near(live.values(1000)[1], 73);
    live.heartRate(4000, 75);
    check(Double.isNaN(live.values(4000)[0]));
    near(live.values(4000)[1], 75);
    live.bike(7000, new double[] {120, Double.NaN, 82, 25});
    check(Double.isNaN(live.values(7000)[1]));
    live.bike(8000, new double[] {120, 90, 82, 25});
    near(live.values(8000)[1], 90);
    live.clear();
    check(Double.isNaN(live.values(8000)[1]));
    Session s = new Session(200, 190);
    s.add(0, new double[] {100, 140, 80, 26});
    s.add(2, new double[] {200, Double.NaN, 90, 30});
    s.add(4, new double[] {Double.NaN, Double.NaN, Double.NaN, Double.NaN});
    s.stop(8);
    near(s.average(0), 150);
    near(s.average(1), 140);
    near(s.validSeconds[0], 4);
    near(s.validSeconds[1], 2);
    near(s.max[0], 200);
    near(s.powerSeconds[0], 2);
    near(s.powerSeconds[3], 2);
    check(Session.zone(110, Double.NaN, Session.POWER) == -1);
    check(Session.zone(110, 200, Session.POWER) == 0);
    check(Session.zone(110.1, 200, Session.POWER) == 1);
    Session gap = new Session(200, 190);
    gap.add(0, new double[] {100, 140, 80, 26});
    gap.add(10, new double[] {200, 150, 90, 30});
    gap.stop(12);
    near(gap.validSeconds[0], 5);
    near(gap.average(0), 140);
    s.add(9, new double[] {900, 200, 100, 50});
    near(s.max[0], 200);
    RollingPower rolling = new RollingPower();
    check(Double.isNaN(rolling.average(0)));
    rolling.add(0, 100);
    rolling.add(1000, 200);
    rolling.add(2000, 300);
    near(rolling.average(2000), 200);
    near(rolling.average(3000), 250);
    check(Double.isNaN(rolling.average(5000)));
    rolling.add(6000, 0);
    near(rolling.average(6000), 0);
    rolling.clear();
    check(Double.isNaN(rolling.average(6000)));
    System.out.println(
        "PASS: rolling power window, expiry, valid zero, reset; decoding, missing HR, malformed"
            + " frames, weighted averages, gaps, zone boundaries, stopped session");
  }
}
