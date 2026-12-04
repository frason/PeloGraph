package com.pelograph;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.util.*;

/** Read-only DirCon client. Never writes fitness control characteristics. */
public final class DirCon implements AutoCloseable {
  public interface Listener {
    void sample(double[] values);

    default void heartRate(double bpm) {}

    void status(String message);
  }

  private volatile boolean closed;
  private volatile Socket socket;
  private final Listener listener;
  private final String host;
  private final int port;

  public DirCon(String host, Listener listener) {
    this(host, 8081, listener);
  }

  DirCon(String host, int port, Listener listener) {
    this.host = host;
    this.port = port;
    this.listener = listener;
  }

  public void start() {
    new Thread(this::run, "grupetto-feed").start();
  }

  public static byte[] uuid(String shortId) {
    UUID u = UUID.fromString("0000" + shortId + "-0000-1000-8000-00805f9b34fb");
    return ByteBuffer.allocate(16)
        .putLong(u.getMostSignificantBits())
        .putLong(u.getLeastSignificantBits())
        .array();
  }

  private static void send(OutputStream out, int kind, int seq, byte[] payload) throws IOException {
    out.write(
        new byte[] {
          1, (byte) kind, (byte) seq, 0, (byte) (payload.length >> 8), (byte) payload.length
        });
    out.write(payload);
    out.flush();
  }

  private static void subscribe(OutputStream out, String characteristic, int sequence)
      throws IOException {
    byte[] request = Arrays.copyOf(uuid(characteristic), 17);
    request[16] = 1;
    send(out, 5, sequence, request);
  }

  private void run() {
    while (!closed) {
      try (Socket s = new Socket()) {
        socket = s;
        s.connect(new InetSocketAddress(host, port), 3000);
        s.setSoTimeout(5000);
        listener.status("Connected · waiting for metrics");
        OutputStream out = s.getOutputStream();
        subscribe(out, "2ad2", 1);
        subscribe(out, "2a37", 2);
        boolean heartSubscribed = false;
        long heartRetry = System.nanoTime() + 5_000_000_000L;
        DataInputStream in = new DataInputStream(s.getInputStream());
        while (!closed) {
          int version = in.readUnsignedByte(), kind = in.readUnsignedByte();
          int sequence = in.readUnsignedByte();
          int result = in.readUnsignedByte();
          int length = in.readUnsignedShort();
          if (version != 1 || length > 4096) throw new IOException("Invalid feed packet");
          byte[] body = new byte[length];
          in.readFully(body);
          if (kind == 5 && sequence == 1 && result != 0)
            throw new IOException("Metrics subscription rejected (" + result + ")");
          if (kind == 5 && sequence == 2) heartSubscribed = result == 0;
          if (kind == 6
              && result == 0
              && length >= 17
              && Arrays.equals(Arrays.copyOf(body, 16), uuid("2a37"))) {
            double bpm;
            try {
              bpm = decodeHeartRate(Arrays.copyOfRange(body, 16, body.length));
            } catch (IOException malformed) {
              bpm = Double.NaN;
            }
            if (!closed) listener.heartRate(bpm);
          }
          if (kind == 6
              && result == 0
              && length >= 18
              && Arrays.equals(Arrays.copyOf(body, 16), uuid("2ad2"))) {
            double[] data = decode(Arrays.copyOfRange(body, 16, body.length));
            if (!closed) listener.sample(data);
          }
          // Grupetto can add its HR service only after a monitor connects.
          if (!closed && !heartSubscribed && System.nanoTime() >= heartRetry) {
            subscribe(out, "2a37", 2);
            heartRetry = System.nanoTime() + 5_000_000_000L;
          }
        }
      } catch (Exception e) {
        if (!closed) listener.status("Connection lost · retrying");
      } finally {
        socket = null;
      }
      if (!closed)
        try {
          Thread.sleep(2000);
        } catch (InterruptedException ignored) {
        }
    }
  }

  public static double[] decode(byte[] payload) throws IOException {
    try {
      ByteBuffer b = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN);
      int flags = b.getShort() & 65535;
      double[] v = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
      if ((flags & 1) == 0) b.getShort(); // speed
      if ((flags & 2) != 0) b.getShort();
      if ((flags & 4) != 0) v[2] = (b.getShort() & 65535) / 2.0;
      if ((flags & 8) != 0) b.getShort();
      if ((flags & 16) != 0) b.position(b.position() + 3);
      if ((flags & 32) != 0) v[3] = b.getShort(); // Grupetto sends whole resistance levels
      if ((flags & 64) != 0) v[0] = b.getShort();
      if ((flags & 128) != 0) b.getShort();
      if ((flags & 256) != 0) b.position(b.position() + 5);
      if ((flags & 512) != 0) {
        int hr = b.get() & 255;
        if (hr > 0) v[1] = hr;
      }
      return v;
    } catch (RuntimeException e) {
      throw new IOException("Incomplete bike data", e);
    }
  }

  public static double decodeHeartRate(byte[] payload) throws IOException {
    try {
      ByteBuffer b = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN);
      int flags = b.get() & 255;
      int bpm = (flags & 1) == 0 ? b.get() & 255 : b.getShort() & 65535;
      boolean contactLost = (flags & 4) != 0 && (flags & 2) == 0;
      return bpm > 0 && !contactLost ? bpm : Double.NaN;
    } catch (RuntimeException e) {
      throw new IOException("Incomplete heart-rate measurement", e);
    }
  }

  public void close() {
    closed = true;
    Socket s = socket;
    if (s != null)
      try {
        s.close();
      } catch (IOException ignored) {
      }
  }
}
