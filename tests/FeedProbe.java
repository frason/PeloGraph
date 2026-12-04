import com.pelograph.DirCon;
import java.util.Arrays;
import java.util.concurrent.*;

/** Read-only integration probe: java FeedProbe <Grupetto IP>. */
public class FeedProbe {
  public static void main(String[] args) throws Exception {
    if (args.length != 1) throw new IllegalArgumentException("Pass the Grupetto hostname");
    CountDownLatch received = new CountDownLatch(3);
    try (DirCon feed =
        new DirCon(
            args[0],
            new DirCon.Listener() {
              public void heartRate(double bpm) {
                System.out.println("Separate heart rate BPM: " + bpm);
              }

              public void status(String s) {
                System.out.println(s);
              }

              public void sample(double[] v) {
                System.out.println(
                    "[power W, HR bpm, cadence rpm, resistance] " + Arrays.toString(v));
                received.countDown();
              }
            })) {
      feed.start();
      if (!received.await(12, TimeUnit.SECONDS))
        throw new AssertionError("Expected three live notifications");
      System.out.println("PASS: production client received three live notifications");
    }
  }
}
