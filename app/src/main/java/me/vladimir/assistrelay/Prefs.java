package me.vladimir.assistrelay;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String DEFAULT_TARGET = "com.openai.chatgpt";
    private static final String FILE = "relay";
    private static final String KEY_TARGET = "target_package";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static boolean getChime(Context c) {
        return sp(c).getBoolean("chime", true);
    }

    static void setChime(Context c, boolean on) {
        sp(c).edit().putBoolean("chime", on).apply();
    }

    static int getLead(Context c) {
        return sp(c).getInt("lead_ms", 300);
    }

    static void setLead(Context c, int ms) {
        sp(c).edit().putInt("lead_ms", ms).apply();
    }

    static boolean getUseRoot(Context c) {
        return sp(c).getBoolean("use_root", false);
    }

    static void setUseRoot(Context c, boolean enabled) {
        sp(c).edit().putBoolean("use_root", enabled).apply();
    }

    static String getLastLog(Context c) {
        return sp(c).getString("last_log", "No activations yet");
    }

    static Boolean lastRequestAccepted(Context c) {
        SharedPreferences prefs = sp(c);
        return prefs.contains("last_accepted") ? prefs.getBoolean("last_accepted", false) : null;
    }

    static void setLastResult(Context c, String message, boolean accepted) {
        sp(c).edit().putString("last_log", message).putBoolean("last_accepted", accepted).apply();
    }

    static String getTarget(Context c) {
        return sp(c).getString(KEY_TARGET, DEFAULT_TARGET);
    }

    static void setTarget(Context c, String pkg) {
        sp(c).edit().putString(KEY_TARGET, pkg).apply();
    }
}
