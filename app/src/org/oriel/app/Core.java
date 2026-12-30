package org.oriel.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * The Blood library (core/): what is wrong, what helps, what a report may say. It is asked with a name and JSON, and has
 * no access to anything itself. Everything here also has an answer for when the library is not there or stops, since
 * Windows runs without it.
 */
final class Core {
    private static final boolean THERE = load();

    private Core() { }

    private static boolean load() {
        try {
            System.loadLibrary("orielcore");
            System.loadLibrary("orieljni");
            Log.i(Kernel.TAG, "core " + new String(call("version".getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
            return true;
        } catch (LinkageError | IllegalStateException e) {
            Log.w(Kernel.TAG, "no core: " + e);
            return false;
        }
    }

    private static native byte[] call(byte[] request);

    /** Null when there is no answer. */
    private static byte[] ask(String question, byte[] about) {
        if (!THERE) return null;
        byte[] name = (question + "\n").getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[name.length + about.length];
        System.arraycopy(name, 0, all, 0, name.length);
        System.arraycopy(about, 0, all, name.length, about.length);
        try {
            return call(all);
        } catch (IllegalStateException | OutOfMemoryError e) {
            Log.w(Kernel.TAG, question + ": " + e);
            return null;
        }
    }

    private static JSONObject ask(String question, JSONObject about) {
        byte[] said = ask(question, about.toString().getBytes(StandardCharsets.UTF_8));
        if (said == null) return null;
        try {
            JSONObject o = new JSONObject(new String(said, StandardCharsets.UTF_8));
            if (!o.has("error")) return o;
            Log.w(Kernel.TAG, question + ": " + o.getString("error"));
        } catch (JSONException e) {
            Log.w(Kernel.TAG, question + ": " + e);
        }
        return null;
    }

    static boolean there() {
        return THERE;
    }

    /** Without what names the user or their files; null when it could not be made sure. */
    static String clean(String s) {
        byte[] said = ask("clean", s.getBytes(StandardCharsets.UTF_8));
        return said == null ? null : new String(said, StandardCharsets.UTF_8);
    }

    static JSONObject health(JSONObject phone) {
        return ask("health", phone);
    }

    // ---- Downloads ----

    /** How long to wait before the next try, in milliseconds. */
    static int pause(int fails, boolean online) {
        try {
            JSONObject o = ask("retry", new JSONObject().put("fails", fails).put("stalled_s", 0).put("online", online).put("metered", false)
                    .put("free_mb", 0).put("left_mb", 0).put("seed", System.nanoTime() & 0xFFFFFF));
            if (o != null) return o.getInt("wait_ms");
        } catch (JSONException e) {
            Log.w(Kernel.TAG, "retry: " + e);
        }
        return Math.min(30000, 3000 << Math.min(fails, 4));
    }

    // ---- The sessions there were ----

    private static final String HISTORY = "sessions";
    /** Of the session that runs: when it began, and how long its desktop took. If the app itself is ended, only these are left. */
    private static final String OPEN = "open since", DESKTOP = "open desktop";

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("history", Context.MODE_PRIVATE);
    }

    private static JSONObject history(Context ctx, JSONObject add) {
        try {
            JSONArray before;
            try {
                before = new JSONArray(prefs(ctx).getString(HISTORY, "[]"));
            } catch (JSONException e) {
                before = new JSONArray();
            }
            JSONArray more = new JSONArray();
            if (add != null) more.put(add);
            return ask("history", new JSONObject().put("sessions", before).put("add", more).put("now", System.currentTimeMillis() / 1000));
        } catch (JSONException e) {
            return null;
        }
    }

    /** "sessions" with the latest first, and what they say together; null without the library. */
    static JSONObject history(Context ctx) {
        return history(ctx, null);
    }

    static void began(Context ctx) {
        prefs(ctx).edit().putLong(OPEN, System.currentTimeMillis()).remove(DESKTOP).commit();
    }

    static void desktop(Context ctx, long startMs) {
        prefs(ctx).edit().putLong(DESKTOP, startMs).apply();
    }

    /** When the session began that ended together with the app, 0 if there is none. */
    static long openSince(Context ctx) {
        return prefs(ctx).getLong(OPEN, 0);
    }

    static long openDesktop(Context ctx) {
        return prefs(ctx).getLong(DESKTOP, 0);
    }

    static void forget(Context ctx) {
        prefs(ctx).edit().remove(HISTORY).apply();
    }

    /**
     * Why a session ended, and what helps ("cause", "level", "signal", "actions"). It is written down with those before it.
     * `code` is null where that is not known; `stopped`: the user or Windows itself wanted the end.
     */
    static synchronized JSONObject ended(Context ctx, Integer code, boolean stopped, long freeBytes, long at, long ranMs, long startMs) {
        prefs(ctx).edit().remove(OPEN).remove(DESKTOP).apply();
        try {
            JSONObject before = history(ctx, null);
            JSONObject end = new JSONObject().put("code", stopped ? 0 : code == null ? -1 : code).put("free_mb", freeBytes >> 20)
                    .put("ran_s", ranMs / 1000).put("desktop_seen", startMs > 0).put("sdk", Build.VERSION.SDK_INT)
                    .put("kills", before == null ? 0 : before.getInt("kills_week"))
                    .put("failed_starts", before == null ? 0 : before.getInt("failed_starts")).put("gpu", !Gpu.unfit());
            JSONObject d = stopped ? new JSONObject().put("cause", "clean").put("level", "ok").put("signal", 0).put("actions", new JSONArray())
                    : ask("ended", end);
            if (d == null) return null;
            JSONObject now = history(ctx, new JSONObject().put("at", at / 1000).put("ran_s", ranMs / 1000)
                    .put("start_ms", startMs).put("cause", d.getString("cause")).put("code", end.getInt("code")));
            if (now != null) prefs(ctx).edit().putString(HISTORY, now.getJSONArray("sessions").toString()).apply();
            return d;
        } catch (JSONException e) {
            Log.w(Kernel.TAG, "ended: " + e);
            return null;
        }
    }

    // ---- Settings in a file ----

    /** The settings as the text of a file, null if that does not work. */
    static String exportSettings(Context ctx) {
        try {
            JSONArray all = new JSONArray();
            for (java.util.Map.Entry<String, ?> e : ctx.getSharedPreferences("app", Context.MODE_PRIVATE).getAll().entrySet()) {
                String kind = e.getValue() instanceof Boolean ? "bool" : e.getValue() instanceof Integer ? "int" : null;
                if (kind != null) all.put(new JSONObject().put("key", e.getKey()).put("kind", kind).put("value", String.valueOf(e.getValue())));
            }
            JSONObject file = ask("settings.write", new JSONObject().put("settings", all));
            return file == null ? null : file.toString(2);
        } catch (JSONException e) {
            return null;
        }
    }

    /** Takes over what is sound in the file. How many settings that were, -1 if it is no such file. */
    static int importSettings(Context ctx, String text) {
        try {
            JSONObject read = ask("settings.read", new JSONObject(text));
            if (read == null || !read.getString("problem").isEmpty()) return -1;
            JSONArray all = read.getJSONArray("settings");
            SharedPreferences.Editor to = ctx.getSharedPreferences("app", Context.MODE_PRIVATE).edit();
            for (int i = 0; i < all.length(); i++) {
                JSONObject s = all.getJSONObject(i);
                if (s.getString("kind").equals("bool")) to.putBoolean(s.getString("key"), Boolean.parseBoolean(s.getString("value")));
                else to.putInt(s.getString("key"), Integer.parseInt(s.getString("value")));
            }
            to.apply();
            return all.length();
        } catch (JSONException | NumberFormatException e) {
            return -1;
        }
    }
}
