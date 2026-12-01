package de.laso46.schwingungsmesser;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

/**
 * Liest Beschleunigung, lineare Beschleunigung, Drehrate, Magnetfeld und Licht direkt vom
 * SensorManager und übergibt sie alle 50 ms gebündelt an die Web-App (window.__nat).
 * Jeder Wert trägt den Zeitstempel des Sensors in ms (SensorEvent.timestamp / 1e6).
 */
public class SensorBridge implements SensorEventListener {

    private static final String[] KEYS = {"a", "l", "g", "m", "x"};
    private static final int[] TYPES = {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_LIGHT
    };
    private static final String[] LABELS = {
            "Beschleunigung inkl. g",
            "Beschleunigung ohne g",
            "Drehrate (Gyroskop)",
            "Magnetfeld",
            "Umgebungslicht"
    };
    private static final String[] UNITS = {"m/s²", "m/s²", "rad/s", "µT", "lx"};
    private static final int FLUSH_MS = 50;

    private final SensorManager sm;
    private final WebView web;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final StringBuilder[] buf = new StringBuilder[KEYS.length];
    private final Object lock = new Object();
    private HandlerThread thread;
    private volatile boolean running;

    SensorBridge(Context context, WebView web) {
        this.sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.web = web;
        for (int i = 0; i < buf.length; i++) buf[i] = new StringBuilder();
    }

    /**
     * Startet die Sensoren. rateHz &lt;= 0 bedeutet so schnell wie möglich.
     * Rückgabe: JSON-Liste der gestarteten Sensoren mit Hardwaredaten.
     */
    @JavascriptInterface
    public synchronized String start(int rateHz) {
        stopInternal();
        thread = new HandlerThread("Sensoren");
        thread.start();
        Handler handler = new Handler(thread.getLooper());
        int fast = rateHz <= 0 ? SensorManager.SENSOR_DELAY_FASTEST : Math.max(4, 1000000 / rateHz);

        StringBuilder info = new StringBuilder("[");
        for (int i = 0; i < TYPES.length; i++) {
            Sensor s = sm.getDefaultSensor(TYPES[i]);
            if (s == null) continue;
            int period = i < 3 ? fast : (i == 3 ? 20000 : SensorManager.SENSOR_DELAY_NORMAL);
            if (!sm.registerListener(this, s, period, handler)) continue;
            if (info.length() > 1) info.append(',');
            int minDelay = s.getMinDelay();
            info.append("{\"key\":\"").append(KEYS[i])
                    .append("\",\"label\":\"").append(LABELS[i])
                    .append("\",\"name\":\"").append(esc(s.getName()))
                    .append("\",\"vendor\":\"").append(esc(s.getVendor()))
                    .append("\",\"unit\":\"").append(UNITS[i])
                    .append("\",\"maxHz\":").append(num(minDelay > 0 ? 1e6 / minDelay : 0))
                    .append(",\"range\":").append(num(s.getMaximumRange()))
                    .append(",\"res\":").append(num(s.getResolution()))
                    .append('}');
        }
        info.append(']');
        running = true;
        main.postDelayed(flush, FLUSH_MS);
        return info.toString();
    }

    @JavascriptInterface
    public synchronized void stop() {
        stopInternal();
    }

    private void stopInternal() {
        running = false;
        sm.unregisterListener(this);
        main.removeCallbacks(flush);
        if (thread != null) {
            thread.quitSafely();
            thread = null;
        }
        synchronized (lock) {
            for (StringBuilder b : buf) b.setLength(0);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        int i;
        switch (e.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER: i = 0; break;
            case Sensor.TYPE_LINEAR_ACCELERATION: i = 1; break;
            case Sensor.TYPE_GYROSCOPE: i = 2; break;
            case Sensor.TYPE_MAGNETIC_FIELD: i = 3; break;
            case Sensor.TYPE_LIGHT: i = 4; break;
            default: return;
        }
        int n = i == 4 ? 1 : 3;
        synchronized (lock) {
            StringBuilder b = buf[i];
            if (b.length() > 0) b.append(',');
            b.append('[').append(num(e.timestamp / 1e6));
            for (int k = 0; k < n && k < e.values.length; k++) b.append(',').append(num(e.values[k]));
            b.append(']');
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private final Runnable flush = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            String js = null;
            synchronized (lock) {
                boolean any = false;
                for (StringBuilder b : buf) if (b.length() > 0) any = true;
                if (any) {
                    StringBuilder o = new StringBuilder("window.__nat&&window.__nat({");
                    for (int i = 0; i < KEYS.length; i++) {
                        if (i > 0) o.append(',');
                        o.append('"').append(KEYS[i]).append("\":[").append(buf[i]).append(']');
                        buf[i].setLength(0);
                    }
                    o.append("})");
                    js = o.toString();
                }
            }
            if (js != null) web.evaluateJavascript(js, null);
            main.postDelayed(this, FLUSH_MS);
        }
    };

    private static String num(double v) {
        return (Double.isNaN(v) || Double.isInfinite(v)) ? "0" : Double.toString(v);
    }

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder o = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') o.append('\\').append(c);
            else if (c >= 0x20) o.append(c);
        }
        return o.toString();
    }
}
