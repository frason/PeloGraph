package com.pelograph;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Tests the real TCP client against a fragmented read-only protocol exchange. */
public final class ProtocolTest {
  public static void main(String[] args) throws Exception {
    runCase(true);
    runCase(false);
    System.out.println(
        "PASS: separate HR subscription, optional-service rejection, fragmented notifications,"
            + " clean disconnect");
  }

  private static void runCase(boolean hasHeartService) throws Exception {
    AtomicReference<Throwable> failure = new AtomicReference<>();
    AtomicReference<double[]> received = new AtomicReference<>();
    CountDownLatch sample = new CountDownLatch(hasHeartService ? 2 : 1);
    AtomicReference<Double> heart = new AtomicReference<>();
    CountDownLatch disconnected = new CountDownLatch(1);
    try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
      server.setSoTimeout(5000);
      Thread fake =
          new Thread(
              () -> {
                try (Socket socket = server.accept()) {
                  socket.setSoTimeout(5000);
                  DataInputStream in = new DataInputStream(socket.getInputStream());
                  byte[] header = new byte[6];
                  in.readFully(header);
                  if (header[0] != 1 || header[1] != 5 || header[4] != 0 || header[5] != 17)
                    throw new AssertionError("Expected a read-only notification subscription");
                  byte[] request = new byte[17];
                  in.readFully(request);
                  if (!Arrays.equals(Arrays.copyOf(request, 16), DirCon.uuid("2ad2"))
                      || request[16] != 1) throw new AssertionError("Wrong metric subscription");
                  in.readFully(header);
                  in.readFully(request);
                  if (header[1] != 5
                      || header[2] != 2
                      || !Arrays.equals(Arrays.copyOf(request, 16), DirCon.uuid("2a37")))
                    throw new AssertionError("Expected optional read-only HR subscription");
                  socket
                      .getOutputStream()
                      .write(new byte[] {1, 5, 2, (byte) (hasHeartService ? 0 : 4), 0, 0});
                  byte[] data = {0x64, 2, 0, 0, (byte) 160, 0, 45, 0, (byte) 210, 0, (byte) 145};
                  ByteBuffer frame = ByteBuffer.allocate(6 + 16 + data.length);
                  frame
                      .put(new byte[] {1, 6, 0, 0, 0, (byte) (16 + data.length)})
                      .put(DirCon.uuid("2ad2"))
                      .put(data);
                  OutputStream out = socket.getOutputStream();
                  for (byte b : frame.array()) {
                    out.write(b);
                    out.flush();
                  }
                  if (hasHeartService) {
                    ByteBuffer hr = ByteBuffer.allocate(24);
                    hr.put(new byte[] {1, 6, 0, 0, 0, 18})
                        .put(DirCon.uuid("2a37"))
                        .put(new byte[] {0, 73});
                    out.write(hr.array());
                    out.flush();
                  }
                  if (in.read() != -1)
                    throw new AssertionError("Unexpected additional client command");
                  disconnected.countDown();
                } catch (Throwable t) {
                  failure.set(t);
                  disconnected.countDown();
                }
              },
              "fake-dircon");
      fake.setDaemon(true);
      fake.start();
      try (DirCon client =
          new DirCon(
              "127.0.0.1",
              server.getLocalPort(),
              new DirCon.Listener() {
                public void sample(double[] values) {
                  received.set(values);
                  sample.countDown();
                }

                public void heartRate(double bpm) {
                  heart.set(bpm);
                  sample.countDown();
                }

                public void status(String status) {}
              })) {
        client.start();
        if (!sample.await(5, TimeUnit.SECONDS))
          throw new AssertionError("No notification received");
        if (hasHeartService && !Double.valueOf(73).equals(heart.get()))
          throw new AssertionError("HR not delivered");
        double[] v = received.get();
        if (v[0] != 210 || v[1] != 145 || v[2] != 80 || v[3] != 45)
          throw new AssertionError(Arrays.toString(v));
      }
      if (!disconnected.await(5, TimeUnit.SECONDS))
        throw new AssertionError("close() left a socket open");
      fake.join(1000);
      if (failure.get() != null) throw new AssertionError("Protocol server failure", failure.get());
    }
    System.out.println(
        "PASS: subscription, fragmented TCP notification, four metrics, no control writes, clean"
            + " disconnect");
  }
}
