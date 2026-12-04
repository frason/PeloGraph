package com.pelograph;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
  private static final int BG = Color.rgb(13, 18, 27),
      PANEL = Color.rgb(22, 29, 40),
      MUTED = Color.rgb(151, 166, 187),
      WHITE = Color.rgb(239, 245, 250),
      GREEN = Color.rgb(112, 226, 177);
  private static final int[] ZONES = {
    0xff7694b7, 0xff5da9e9, 0xff6bcba1, 0xffe6cc69, 0xffef9d59, 0xffe66c79, 0xffb889e8
  };
  private static final String[] NAMES = {"POWER", "HEART RATE", "CADENCE", "RESISTANCE"},
      UNITS = {"W", "BPM", "RPM", "%"};
  private final Handler handler = new Handler();
  private final TextView[] readings = new TextView[4], details = new TextView[4];
  private final Graph[] graphs = new Graph[4];
  private final ZoneGauge[] zoneGauges = new ZoneGauge[2];
  private final RollingPower rollingPower = new RollingPower();
  private final LiveMetrics liveMetrics = new LiveMetrics();
  private static final int VIEW_BOTH = 0, VIEW_CURRENT = 1, VIEW_TIMELINE = 2;
  private final boolean[] timelineVisible = {true, true, true, true};
  private final LinearLayout[] metricCards = new LinearLayout[4];
  private LinearLayout metricsRow, timelineLegend;
  private TextView emptyTimelines;
  private int viewMode = VIEW_BOTH;
  private TextView status, timer;
  private Button start, review;
  private Session session;
  private long started, lastSample;
  private double[] current = missing();
  private double ftp = 200, maxHr = 190;
  private boolean configured, demo, destroyed;
  private String host = "127.0.0.1", connection = "Connecting to Grupetto";
  private DirCon client;
  private int generation;

  private static double[] missing() {
    return new double[] {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
  }

  private int dp(float n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  @Override
  public void onCreate(Bundle saved) {
    super.onCreate(saved);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().getDecorView().setSystemUiVisibility(5894);
    android.content.SharedPreferences p = getSharedPreferences("settings", 0);
    ftp = p.getFloat("ftp", 200);
    maxHr = p.getFloat("maxHr", 190);
    host = p.getString("host", "127.0.0.1");
    configured = p.getBoolean("configured", false);
    viewMode = p.getInt("viewMode", VIEW_BOTH);
    if (viewMode < VIEW_BOTH || viewMode > VIEW_TIMELINE) viewMode = VIEW_BOTH;
    for (int i = 0; i < 4; i++) timelineVisible[i] = p.getBoolean("timelineVisible_" + i, true);
    build();
    connect();
    handler.post(tick);
    if (!configured) handler.post(() -> settings());
  }

  private GradientDrawable background(int color, int radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radius));
    return d;
  }

  private TextView text(String value, int sp, int color) {
    TextView t = new TextView(this);
    t.setText(value);
    t.setTextSize(sp);
    t.setTextColor(color);
    return t;
  }

  private Button button(String value, Runnable action) {
    Button b = new Button(this);
    b.setText(value);
    b.setTextColor(WHITE);
    b.setTextSize(12);
    b.setAllCaps(false);
    b.setBackground(background(PANEL, 8));
    b.setOnClickListener(v -> action.run());
    return b;
  }

  private void build() {
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(dp(20), dp(12), dp(20), dp(10));
    root.setBackgroundColor(BG);
    setContentView(root);
    LinearLayout header = new LinearLayout(this);
    header.setGravity(Gravity.CENTER_VERTICAL);
    TextView brand = text("PELO / GRAPH", 20, WHITE);
    brand.setTypeface(null, Typeface.BOLD);
    header.addView(brand);
    status = text("Connecting to Grupetto", 12, MUTED);
    status.setPadding(dp(20), 0, 0, 0);
    header.addView(status, new LinearLayout.LayoutParams(0, dp(40), 1));
    status.setGravity(Gravity.CENTER_VERTICAL);
    timer = text("00:00", 24, WHITE);
    timer.setTypeface(Typeface.MONOSPACE);
    header.addView(timer);
    Button settings = button("Settings", this::settings);
    LinearLayout.LayoutParams settingLp = new LinearLayout.LayoutParams(dp(90), dp(40));
    settingLp.leftMargin = dp(14);
    header.addView(settings, settingLp);
    root.addView(header);
    LinearLayout metrics = new LinearLayout(this);
    metricsRow = metrics;
    metrics.setGravity(Gravity.CENTER_VERTICAL);
    metrics.setPadding(0, dp(8), 0, dp(8));
    for (int index : new int[] {2, 0, 1, 3}) {
      LinearLayout card = new LinearLayout(this);
      metricCards[index] = card;
      card.setOrientation(LinearLayout.VERTICAL);
      card.setGravity(Gravity.CENTER);
      card.setBackground(background(PANEL, 10));
      TextView label = text(NAMES[index], 11, MUTED);
      label.setLetterSpacing(.12f);
      label.setGravity(Gravity.CENTER);
      card.addView(label, new LinearLayout.LayoutParams(-1, -2));
      readings[index] = text("—", index < 2 ? 42 : 28, WHITE);
      readings[index].setTypeface(null, Typeface.BOLD);
      readings[index].setGravity(Gravity.CENTER);
      card.addView(readings[index], new LinearLayout.LayoutParams(-1, -2));
      details[index] = text(index < 2 ? "Waiting for sensor" : UNITS[index], 11, MUTED);
      details[index].setGravity(Gravity.CENTER);
      card.addView(details[index], new LinearLayout.LayoutParams(-1, -2));
      if (index < 2) {
        zoneGauges[index] = new ZoneGauge(index);
        LinearLayout.LayoutParams gaugeLp = new LinearLayout.LayoutParams(-1, dp(38));
        gaugeLp.setMargins(dp(15), dp(4), dp(15), 0);
        card.addView(zoneGauges[index], gaugeLp);
      }
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(150), 1);
      lp.setMargins(dp(3), 0, dp(3), 0);
      metrics.addView(card, lp);
    }
    root.addView(metrics);
    LinearLayout legend = new LinearLayout(this);
    timelineLegend = legend;
    legend.addView(
        text("SESSION TIMELINE", 10, MUTED), new LinearLayout.LayoutParams(0, dp(24), 1));
    legend.addView(text("Solid: live     Dashed: running average", 10, MUTED));
    root.addView(legend);
    for (int i = 0; i < 4; i++) {
      graphs[i] = new Graph(i);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
      lp.bottomMargin = dp(5);
      root.addView(graphs[i], lp);
    }
    emptyTimelines = text("No timelines selected. Choose metrics in Settings.", 18, MUTED);
    emptyTimelines.setGravity(Gravity.CENTER);
    root.addView(emptyTimelines, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout footer = new LinearLayout(this);
    footer.setGravity(Gravity.CENTER_VERTICAL);
    footer.setPadding(0, dp(4), 0, 0);
    TextView note = text("Full session · local to this ride", 11, MUTED);
    footer.addView(note, new LinearLayout.LayoutParams(0, dp(42), 1));
    review = button("Session summary", this::summary);
    review.setEnabled(false);
    footer.addView(review, new LinearLayout.LayoutParams(dp(155), dp(42)));
    start = button("Start session", this::toggle);
    start.setTextColor(BG);
    start.setBackground(background(GREEN, 8));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(160), dp(42));
    lp.leftMargin = dp(10);
    footer.addView(start, lp);
    root.addView(footer);
    applyDisplayPreferences();
  }

  private void applyDisplayPreferences() {
    boolean currentOnly = viewMode == VIEW_CURRENT;
    metricsRow.setVisibility(viewMode == VIEW_TIMELINE ? View.GONE : View.VISIBLE);
    metricsRow.setLayoutParams(
        currentOnly
            ? new LinearLayout.LayoutParams(-1, 0, 1)
            : new LinearLayout.LayoutParams(-1, -2));
    for (int i = 0; i < 4; i++) {
      LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) metricCards[i].getLayoutParams();
      lp.height = currentOnly ? LinearLayout.LayoutParams.MATCH_PARENT : dp(150);
      metricCards[i].setLayoutParams(lp);
      readings[i].setTextSize(currentOnly ? (i < 2 ? 76 : 52) : (i < 2 ? 42 : 28));
      details[i].setTextSize(currentOnly ? 12 : 11);
    }
    int count = 0;
    for (int i = 0; i < 4; i++) {
      boolean visible = !currentOnly && timelineVisible[i];
      graphs[i].setVisibility(visible ? View.VISIBLE : View.GONE);
      if (visible) count++;
    }
    timelineLegend.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
    emptyTimelines.setVisibility(!currentOnly && count == 0 ? View.VISIBLE : View.GONE);
  }

  private void connect() {
    if (client != null) client.close();
    final int token = ++generation;
    current = missing();
    lastSample = 0;
    rollingPower.clear();
    liveMetrics.clear();
    if (demo) {
      connection = "DEMO · simulated sensors";
      return;
    }
    connection = "Connecting to Grupetto";
    client =
        new DirCon(
            host,
            new DirCon.Listener() {
              public void sample(double[] values) {
                handler.post(() -> {
                  if (token != generation || destroyed) return;
                  current = values;
                  lastSample = SystemClock.elapsedRealtime();
                  rollingPower.add(lastSample, values[0]);
                  liveMetrics.bike(lastSample, values);
                  connection = "Grupetto · live";
                });
              }

              public void heartRate(double bpm) {
                handler.post(() -> {
                  if (token != generation || destroyed) return;
                  liveMetrics.heartRate(SystemClock.elapsedRealtime(), bpm);
                });
              }

              public void status(String msg) {
                handler.post(() -> {
                  if (token != generation || destroyed) return;
                  connection = msg;
                });
              }
            });
    client.start();
  }

  private final Runnable tick =
      new Runnable() {
        public void run() {
          if (destroyed) return;
          long now = SystemClock.elapsedRealtime();
          if (demo) {
            double t = now / 1000.0;
            current =
                new double[] {
                  ftp * (.72 + .20 * Math.sin(t / 17)),
                  maxHr * (.72 + .06 * Math.sin(t / 23)),
                  82 + 7 * Math.sin(t / 9),
                  38 + 8 * Math.sin(t / 17)
                };
            lastSample = now;
            rollingPower.add(now, current[0]);
            liveMetrics.bike(now, current);
          }
          boolean fresh = lastSample > 0 && now - lastSample <= 3000;
          double[] values = liveMetrics.values(now);
          boolean heartFresh = Double.isFinite(values[1]);
          if (session != null && session.running) session.add((now - started) / 1000.0, values);
          status.setText(
              demo
                  ? "DEMO · simulated sensors"
                  : fresh
                      ? "Grupetto · live" + (Double.isNaN(values[1]) ? " · HR unavailable" : "")
                      : heartFresh
                          ? "Grupetto · HR live · bike data unavailable"
                          : connection.equals("Grupetto · live")
                              ? "Connection lost · waiting for data"
                              : connection);
          status.setTextColor(demo ? 0xffe6cc69 : fresh || heartFresh ? GREEN : MUTED);
          for (int i = 0; i < 4; i++) {
            double displayed = i == 0 && fresh ? rollingPower.average(now) : values[i];
            readings[i].setText(format(displayed));
            readings[i].setTextColor(WHITE);
            if (i < 2) {
              double base = i == 0 ? ftp : maxHr;
              int z = Session.zone(displayed, base, i == 0 ? Session.POWER : Session.HEART);
              if (z >= 0) readings[i].setTextColor(ZONES[z]);
              zoneGauges[i].update(displayed, base);
              details[i].setText(
                  UNITS[i]
                      + (i == 0 ? " · 3s" : "")
                      + (z < 0 ? " · no signal" : " · ZONE " + (z + 1))
                      + (session != null ? "   AVG " + format(session.average(i)) : ""));
            }
            graphs[i].invalidate();
          }
          timer.setText(clock(session == null ? 0 : session.duration));
          handler.postDelayed(this, 1000);
        }
      };

  private static String format(double value) {
    return Double.isFinite(value) ? String.format(Locale.US, "%.0f", value) : "—";
  }

  private static String clock(double s) {
    int n = (int) s;
    return n >= 3600
        ? String.format(Locale.US, "%d:%02d:%02d", n / 3600, n / 60 % 60, n % 60)
        : String.format(Locale.US, "%02d:%02d", n / 60, n % 60);
  }

  private void toggle() {
    if (session != null && session.running) {
      session.stop((SystemClock.elapsedRealtime() - started) / 1000.0);
      start.setText("New session");
      review.setEnabled(true);
      for (Graph g : graphs) g.invalidate();
      return;
    }
    if (!configured) {
      settings();
      return;
    }
    if (session != null)
      new AlertDialog.Builder(this)
          .setTitle("Clear the previous session?")
          .setMessage(
              "Starting a new session clears these graphs and the summary. Session history is not"
                  + " saved in v1.")
          .setNegativeButton("Keep session", null)
          .setPositiveButton("Start new", (d, w) -> begin())
          .show();
    else begin();
  }

  private void begin() {
    session = new Session(ftp, maxHr);
    started = SystemClock.elapsedRealtime();
    session.add(0, liveMetrics.values(started));
    start.setText("Stop session");
    review.setEnabled(false);
  }

  private EditText field(LinearLayout box, String label, String value, boolean numeric) {
    box.addView(text(label, 13, MUTED));
    EditText input = new EditText(this);
    input.setSingleLine(true);
    input.setText(value);
    input.setTextColor(WHITE);
    input.setInputType(numeric ? 2 : 1);
    box.addView(input);
    return input;
  }

  private void settings() {
    boolean recording = session != null && session.running;
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(24), dp(10), dp(24), dp(12));
    box.addView(text("Dashboard view", 14, WHITE));
    RadioGroup views = new RadioGroup(this);
    views.setOrientation(LinearLayout.HORIZONTAL);
    String[] choices = {"Current + timeline", "Current only", "Timeline only"};
    RadioButton[] viewOptions = new RadioButton[choices.length];
    for (int i = 0; i < choices.length; i++) {
      RadioButton option = new RadioButton(this);
      option.setId(View.generateViewId());
      viewOptions[i] = option;
      option.setText(choices[i]);
      option.setTextColor(WHITE);
      option.setTextSize(13);
      views.addView(option, new RadioGroup.LayoutParams(0, dp(48), 1));
    }
    views.check(viewOptions[viewMode].getId());
    box.addView(views);
    TextView timelineHeading = text("Timeline metrics", 14, WHITE);
    timelineHeading.setPadding(0, dp(8), 0, 0);
    box.addView(timelineHeading);
    LinearLayout toggles = new LinearLayout(this);
    CheckBox[] metrics = new CheckBox[4];
    String[] metricLabels = {"Power", "Heart rate", "Cadence", "Resistance"};
    for (int i = 0; i < 4; i++) {
      CheckBox check = new CheckBox(this);
      check.setText(metricLabels[i]);
      check.setTextColor(WHITE);
      check.setTextSize(13);
      check.setChecked(timelineVisible[i]);
      metrics[i] = check;
      toggles.addView(check, new LinearLayout.LayoutParams(0, dp(48), 1));
    }
    box.addView(toggles);
    box.addView(
        text(
            "Hidden timelines keep recording. All four current readings remain available.",
            12,
            MUTED));
    TextView sensorHeading = text("Sensors and zones", 14, WHITE);
    sensorHeading.setPadding(0, dp(16), 0, dp(8));
    box.addView(sensorHeading);
    EditText power = field(box, "Your FTP (watts)", configured ? format(ftp) : "", true),
        hr = field(box, "Your maximum heart rate (BPM)", configured ? format(maxHr) : "", true),
        address = field(box, "Grupetto host · 127.0.0.1 on the Bike", host, false);
    CheckBox demoBox = new CheckBox(this);
    demoBox.setText("Demo mode — simulated data");
    demoBox.setTextColor(WHITE);
    demoBox.setChecked(demo);
    box.addView(demoBox);
    power.setEnabled(!recording);
    hr.setEnabled(!recording);
    address.setEnabled(!recording);
    demoBox.setEnabled(!recording);
    box.addView(
        text(
            recording
                ? "Display changes apply during your session. Stop to change sensor or zone"
                    + " settings."
                : "Zone boundaries are fixed. Settings are saved; recorded sessions are not.",
            12,
            MUTED));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(box);
    AlertDialog dialog =
        new AlertDialog.Builder(this)
            .setTitle("Dashboard settings")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create();
    dialog.show();
    dialog
        .getButton(DialogInterface.BUTTON_POSITIVE)
        .setOnClickListener(v -> {
          try {
            double f = Double.parseDouble(power.getText().toString()),
                h = Double.parseDouble(hr.getText().toString());
            String a = address.getText().toString().trim();
            if (!Double.isFinite(f) || f < 1 || f > 2000) {
              power.setError("Enter FTP from 1 to 2000 watts");
              return;
            }
            if (!Double.isFinite(h) || h < 50 || h > 250) {
              hr.setError("Enter maximum HR from 50 to 250 BPM");
              return;
            }
            if (a.isEmpty() || a.contains(":") || a.contains("/")) {
              address.setError("Enter an IPv4 address or hostname, without a port");
              return;
            }
            boolean reconnect = !host.equals(a) || demo != demoBox.isChecked();
            ftp = f;
            maxHr = h;
            host = a;
            demo = demoBox.isChecked();
            configured = true;
            for (int i = 0; i < viewOptions.length; i++)
              if (viewOptions[i].isChecked()) viewMode = i;
            android.content.SharedPreferences.Editor prefs =
                getSharedPreferences("settings", 0).edit();
            prefs
                .putFloat("ftp", (float) ftp)
                .putFloat("maxHr", (float) maxHr)
                .putString("host", host)
                .putBoolean("configured", true)
                .putInt("viewMode", viewMode);
            for (int i = 0; i < 4; i++) {
              timelineVisible[i] = metrics[i].isChecked();
              prefs.putBoolean("timelineVisible_" + i, timelineVisible[i]);
            }
            prefs.apply();
            applyDisplayPreferences();
            if (reconnect) connect();
            dialog.dismiss();
          } catch (NumberFormatException e) {
            power.setError("Enter FTP and maximum heart rate");
          }
        });
  }

  private void summary() {
    if (session == null) return;
    StringBuilder b = new StringBuilder("Duration  " + clock(session.duration) + "\n\n");
    for (int i = 0; i < 4; i++)
      b.append(NAMES[i])
          .append("\nAverage ")
          .append(format(session.average(i)))
          .append(" ")
          .append(UNITS[i])
          .append("    Maximum ")
          .append(format(session.max[i]))
          .append(" ")
          .append(UNITS[i])
          .append("\n\n");
    b.append("POWER ZONES\n");
    for (int i = 0; i < 7; i++)
      b.append("Zone ")
          .append(i + 1)
          .append("    ")
          .append(clock(session.powerSeconds[i]))
          .append("\n");
    b.append("\nHEART-RATE ZONES\n");
    for (int i = 0; i < 5; i++)
      b.append("Zone ")
          .append(i + 1)
          .append("    ")
          .append(clock(session.heartSeconds[i]))
          .append("\n");
    b.append("\nMissing sensor readings are excluded from averages and zone totals.");
    TextView t = text(b.toString(), 16, WHITE);
    t.setPadding(dp(24), dp(12), dp(24), dp(12));
    ScrollView sc = new ScrollView(this);
    sc.addView(t);
    new AlertDialog.Builder(this)
        .setTitle("Session summary")
        .setView(sc)
        .setPositiveButton("Done", null)
        .show();
  }

  @Override
  public void onBackPressed() {
    if (session != null)
      new AlertDialog.Builder(this)
          .setTitle("Leave PeloGraph?")
          .setMessage("This session is not saved. Leaving clears it.")
          .setNegativeButton("Stay", null)
          .setPositiveButton("Leave", (d, w) -> finish())
          .show();
    else super.onBackPressed();
  }

  @Override
  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus) getWindow().getDecorView().setSystemUiVisibility(5894);
  }

  @Override
  protected void onDestroy() {
    destroyed = true;
    generation++;
    handler.removeCallbacksAndMessages(null);
    if (client != null) client.close();
    super.onDestroy();
  }

  /** Equal-width zone segments; the marker interpolates within the current zone. */
  private final class ZoneGauge extends View {
    private final int metric;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pointer = new Path();
    private double value = Double.NaN, base = 1;

    ZoneGauge(int metric) {
      super(MainActivity.this);
      this.metric = metric;
    }

    void update(double value, double base) {
      this.value = value;
      this.base = base;
      int zone = Session.zone(value, base, metric == 0 ? Session.POWER : Session.HEART);
      setContentDescription(
          NAMES[metric]
              + (zone < 0
                  ? ": no signal"
                  : ": " + format(value) + " " + UNITS[metric] + ", zone " + (zone + 1)));
      invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      double[] bounds = metric == 0 ? Session.POWER : Session.HEART;
      int count = bounds.length + 1, zone = Session.zone(value, base, bounds);
      float left = dp(4), width = getWidth() - dp(8), segment = width / count;
      float barTop = dp(11), barBottom = dp(22);
      paint.setStyle(Paint.Style.FILL);
      for (int i = 0; i < count; i++) {
        float x = left + i * segment;
        paint.setColor(ZONES[i]);
        paint.setAlpha(zone < 0 ? 90 : i == zone ? 255 : 140);
        canvas.drawRoundRect(
            x + dp(1), barTop, x + segment - dp(1), barBottom, dp(2), dp(2), paint);
        paint.setAlpha(255);
        paint.setColor(i == zone ? WHITE : MUTED);
        paint.setTextSize(dp(9));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Z" + (i + 1), x + segment / 2, dp(35), paint);
      }
      if (zone < 0) return;
      double lower = zone == 0 ? 0 : bounds[zone - 1];
      // Power Z7 is open ended; show values above 175% FTP at the upper edge.
      double upper = zone < bounds.length ? bounds[zone] : metric == 0 ? 1.75 : 1.0;
      double fraction = Math.max(0, Math.min(1, (value / base - lower) / (upper - lower)));
      float x = left + (float) (zone + fraction) * segment;
      x = Math.max(left + dp(2), Math.min(left + width - dp(2), x));
      paint.setColor(WHITE);
      paint.setAlpha(255);
      pointer.reset();
      pointer.moveTo(x, barTop - dp(1));
      pointer.lineTo(x - dp(4), dp(2));
      pointer.lineTo(x + dp(4), dp(2));
      pointer.close();
      canvas.drawPath(pointer, paint);
      paint.setStrokeWidth(dp(2));
      canvas.drawLine(x, barTop, x, barBottom, paint);
    }
  }

  private final class Graph extends View {
    final int metric;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Path path = new Path();
    final DashPathEffect averageDash = new DashPathEffect(new float[] {dp(5), dp(4)}, 0);

    Graph(int i) {
      super(MainActivity.this);
      metric = i;
      setContentDescription(NAMES[i] + " over elapsed session time");
    }

    private void label(Canvas c, String text, float x, float y, int size, int color) {
      p.setColor(color);
      p.setTextSize(dp(size));
      p.setStyle(Paint.Style.FILL);
      c.drawText(text, x, y, p);
    }

    @Override
    protected void onDraw(Canvas c) {
      float w = getWidth(), h = getHeight();
      p.setColor(PANEL);
      c.drawRoundRect(0, 0, w, h, dp(8), dp(8), p);
      float left = dp(110), right = w - dp(36), top = dp(8), bottom = h - dp(20);
      if (bottom <= top) return;
      label(c, NAMES[metric], dp(12), h / 2 - dp(23), 10, MUTED);
      label(c, "SESSION AVG", dp(12), h / 2 - dp(6), 9, MUTED);
      label(
          c,
          format(session == null ? Double.NaN : session.average(metric)) + " " + UNITS[metric],
          dp(12),
          h / 2 + dp(16),
          17,
          WHITE);
      double base =
          metric == 0
              ? (session != null ? session.ftp : ftp)
              : (session != null ? session.maxHr : maxHr);
      double ymax = metric == 0 ? base * 1.7 : metric == 1 ? base * 1.05 : metric == 2 ? 120 : 100;
      if (session != null && !Double.isNaN(session.max[metric]))
        ymax = Math.max(ymax, session.max[metric] * 1.1);
      double[] bounds = metric == 0 ? Session.POWER : Session.HEART;
      if (metric < 2) {
        double prev = 0;
        for (int i = 0; i <= bounds.length; i++) {
          double limit = i == bounds.length ? ymax : base * bounds[i];
          p.setColor(ZONES[i]);
          p.setAlpha(25);
          c.drawRect(
              left,
              (float) (bottom - limit / ymax * (bottom - top)),
              right,
              (float) (bottom - prev / ymax * (bottom - top)),
              p);
          p.setAlpha(255);
          prev = limit;
        }
      }
      p.setColor(0xff344050);
      p.setStrokeWidth(1);
      c.drawLine(left, bottom, right, bottom, p);
      double duration = session == null ? 0 : session.duration;
      double scale = Math.max(1, duration);
      for (int j = 0; j < 5; j++) {
        float x = left + (right - left) * j / 4;
        p.setColor(0xff293443);
        c.drawLine(x, top, x, bottom, p);
        label(c, clock(duration * j / 4), x - dp(12), h - dp(5), 9, MUTED);
      }
      label(c, format(ymax), right + dp(5), top + dp(7), 9, MUTED);
      label(c, "0", right + dp(5), bottom, 9, MUTED);
      if (session == null || session.points.isEmpty()) {
        label(
            c,
            "Press Start to record your ride",
            left + dp(15),
            (top + bottom) / 2 + dp(4),
            11,
            MUTED);
        return;
      }
      c.save();
      c.clipRect(left, top, right, bottom);
      for (int line = 0; line < (metric < 2 ? 2 : 1); line++) {
        path.reset();
        boolean active = false;
        double prevTime = -100;
        float lastX = -100;
        int count = 0;
        for (Session.Point pt : session.points) {
          double value = line == 0 ? pt.values[metric] : pt.averages[metric];
          if (!Double.isFinite(pt.values[metric]) || !Double.isFinite(value)) {
            active = false;
            continue;
          }
          float x = left + (float) (pt.time / scale) * (right - left),
              y = bottom - (float) (value / ymax) * (bottom - top);
          if (pt.time - prevTime > 3.1) active = false;
          // Keep drawing bounded by display width as long sessions grow.
          if (active && x - lastX < .75f && count++ % 4 != 0) {
            prevTime = pt.time;
            continue;
          }
          if (!active) path.moveTo(x, y);
          else path.lineTo(x, y);
          active = true;
          prevTime = pt.time;
          lastX = x;
        }
        p.setColor(
            line == 1
                ? WHITE
                : metric == 0
                    ? GREEN
                    : metric == 1 ? 0xfff08ba5 : metric == 2 ? 0xff7fb9f3 : 0xffc2a2f1);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(line == 1 ? 1.4f : 1.8f));
        p.setPathEffect(line == 1 ? averageDash : null);
        c.drawPath(path, p);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
      }
      c.restore();
    }
  }
}
