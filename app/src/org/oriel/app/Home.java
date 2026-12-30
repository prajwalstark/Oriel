package org.oriel.app;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.os.StatFs;
import android.os.storage.StorageManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Arrays;

/** What the home screen knows: how this phone is, for {@link Core} to judge, and the words for what that says. */
final class Home {
    private Home() { }

    /** The phone as the core wants to know it, and its judgement; null without the core. Takes a moment. */
    static JSONObject health(Context ctx, Kernel kernel) {
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ctx.getSystemService(ActivityManager.class).getMemoryInfo(memory);
        JSONObject history = Core.history(ctx);
        try {
            return Core.health(new JSONObject()
                    .put("sdk", Build.VERSION.SDK_INT)
                    .put("arm64", Arrays.asList(Build.SUPPORTED_ABIS).contains("arm64-v8a"))
                    .put("page_kb", Kernel.pageSize() / 1024)
                    .put("ram_mb", memory.totalMem >> 20)
                    .put("free_mb", free(ctx) >> 20)
                    .put("need_mb", Setup.needed(ctx) >> 20)
                    .put("installed", kernel.installed())
                    .put("gpu", Gpu.unwanted(ctx) ? "off" : !Gpu.known() ? "unknown" : Gpu.fits() ? "ok" : "unfit")
                    .put("notifications", ctx.getSystemService(NotificationManager.class).areNotificationsEnabled())
                    .put("battery_free", ctx.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(ctx.getPackageName()))
                    .put("files", Older.mayUseFiles(ctx))
                    .put("kills", history == null ? 0 : history.getInt("kills_week")));
        } catch (JSONException e) {
            return null;
        }
    }

    static long free(Context ctx) {
        return new StatFs(ctx.getFilesDir().getPath()).getAvailableBytes();
    }

    /** What the app takes with all of Windows, as Android counts it; -1 if it does not say. */
    static long taken(Context ctx) {
        try {
            StorageStats s = ctx.getSystemService(StorageStatsManager.class)
                    .queryStatsForPackage(StorageManager.UUID_DEFAULT, ctx.getPackageName(), Process.myUserHandle());
            return s.getAppBytes() + s.getDataBytes();
        } catch (IOException | RuntimeException | android.content.pm.PackageManager.NameNotFoundException e) {
            return -1;
        }
    }

    /** Whether this is among what helps. */
    static boolean helps(JSONObject diagnosis, String action) {
        JSONArray all = diagnosis == null ? null : diagnosis.optJSONArray("actions");
        for (int i = 0; all != null && i < all.length(); i++) if (action.equals(all.optString(i))) return true;
        return false;
    }

    static int title(String check) {
        switch (check) {
            case "system": return R.string.check_system;
            case "space": return R.string.check_space;
            case "memory": return R.string.check_memory;
            case "gpu": return R.string.check_gpu;
            case "background": return R.string.check_background;
            case "notifications": return R.string.check_notifications;
            default: return R.string.check_files;
        }
    }

    static String about(Context ctx, String check, String state, long value) {
        switch (check + "/" + state) {
            case "system/old": return ctx.getString(R.string.check_system_old);
            case "system/processor": return ctx.getString(R.string.check_system_processor);
            case "system/pages": return ctx.getString(R.string.unfit_pages, value);
            case "system/fits": return ctx.getString(R.string.check_system_fits, Build.VERSION.RELEASE);
            case "space/full": return ctx.getString(R.string.check_space_full, size(ctx, value));
            case "space/needs": return ctx.getString(R.string.check_space_needs, size(ctx, value));
            case "space/low": return ctx.getString(R.string.check_space_low, size(ctx, value));
            case "space/enough": return ctx.getString(R.string.check_space_enough, size(ctx, value));
            case "memory/little": return ctx.getString(R.string.check_memory_little, size(ctx, value));
            case "memory/enough": return size(ctx, value);
            case "gpu/draws": return ctx.getString(R.string.check_gpu_draws);
            case "gpu/off": return ctx.getString(R.string.check_gpu_off);
            case "gpu/unfit": return ctx.getString(R.string.check_gpu_unfit);
            case "gpu/unknown": return ctx.getString(R.string.check_gpu_unknown);
            case "background/killed": return ctx.getResources().getQuantityString(R.plurals.check_background_killed, (int) value, (int) value);
            case "background/restricted": return ctx.getString(R.string.check_background_restricted);
            case "background/free": return ctx.getString(R.string.check_background_free);
            case "notifications/on": return ctx.getString(R.string.check_notifications_on);
            case "notifications/off": return ctx.getString(R.string.check_notifications_off);
            case "files/on": return ctx.getString(R.string.check_files_on);
            default: return ctx.getString(R.string.check_files_off);
        }
    }

    private static String size(Context ctx, long mb) {
        return android.text.format.Formatter.formatShortFileSize(ctx, mb << 20);
    }

    /** Why a session ended, in a few words. */
    static int cause(String cause) {
        switch (cause) {
            case "clean": return R.string.cause_clean;
            case "space": return R.string.cause_space;
            case "killed": case "killed_often": return R.string.cause_killed;
            case "forbidden": return R.string.cause_forbidden;
            case "crashed": return R.string.cause_crashed;
            case "fatal": return R.string.cause_fatal;
            default: return R.string.cause_unknown;
        }
    }

    static String level(String cause) {
        switch (cause) {
            case "clean": return "ok";
            case "killed": case "killed_often": case "unknown": return "warning";
            default: return "error";
        }
    }

    /** "2 h 5 min", "12 min", "40 s" */
    static String span(Context ctx, long seconds) {
        if (seconds < 60) return ctx.getString(R.string.span_seconds, seconds);
        if (seconds < 3600) return ctx.getString(R.string.span_minutes, seconds / 60);
        return ctx.getString(R.string.span_hours, seconds / 3600, seconds / 60 % 60);
    }
}
