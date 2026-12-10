package io.github.zerftein.moeclock;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads the GIF digit assets (one folder of PNG frames + delays per digit)
 * that the widget renders. Mirrors the asset layout used by the GNOME
 * extension and the Windows port: assets/frames/<digit>/<frame>.png plus
 * assets/digits.json describing frame counts and delays.
 */
final class DigitAssets {

    static final class Digit {
        final Bitmap[] frames;
        final long[] delaysMs;

        Digit(Bitmap[] frames, long[] delaysMs) {
            this.frames = frames;
            this.delaysMs = delaysMs;
        }
    }

    private static final Object LOCK = new Object();
    private static Map<String, Digit> cache;

    private DigitAssets() {
    }

    static Map<String, Digit> get(Context context) throws IOException {
        synchronized (LOCK) {
            if (cache != null) {
                return cache;
            }

            String json;
            try (InputStream in = context.getAssets().open("digits.json")) {
                StringBuilder sb = new StringBuilder();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    sb.append(new String(buf, 0, n, "UTF-8"));
                }
                json = sb.toString();
            }

            Map<String, Digit> result = new HashMap<>();
            try {
                JSONObject root = new JSONObject(json);
                JSONObject digits = root.getJSONObject("digits");

                for (int d = 0; d <= 9; d++) {
                    String key = String.valueOf(d);
                    JSONObject info = digits.getJSONObject(key);
                    JSONArray delays = info.getJSONArray("delays");

                    int count = info.getInt("frames");
                    Bitmap[] frames = new Bitmap[count];
                    long[] delaysMs = new long[count];

                    for (int i = 0; i < count; i++) {
                        String path = "frames/" + key + "/" + String.format("%02d", i) + ".png";
                        Bitmap bmp = BitmapFactory.decodeStream(context.getAssets().open(path));
                        if (bmp == null) {
                            throw new IOException("Cannot decode frame: " + path);
                        }
                        frames[i] = bmp;
                        delaysMs[i] = Math.max(20L, delays.getLong(i));
                    }

                    result.put(key, new Digit(frames, delaysMs));
                }
            } catch (JSONException e) {
                throw new IOException("Malformed digits.json", e);
            }

            cache = result;
            return cache;
        }
    }

    static void release() {
        synchronized (LOCK) {
            if (cache != null) {
                for (Digit digit : cache.values()) {
                    for (Bitmap frame : digit.frames) {
                        if (frame != null && !frame.isRecycled()) {
                            frame.recycle();
                        }
                    }
                }
                cache = null;
            }
        }
    }
}
