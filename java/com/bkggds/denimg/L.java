package com.bkggds.denimg;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

/** Tiny localization helper: "system" follows the device language, otherwise en/vi. */
public final class L {

    private static final String PREFS = "denimg";

    private L() {
    }

    public static String langPref(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", "system");
    }

    public static void setLangPref(Context ctx, String value) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", value).apply();
    }

    /** True when the UI should be shown in Vietnamese. */
    public static boolean isVi(Context ctx) {
        String pref = langPref(ctx);
        if ("vi".equals(pref)) return true;
        if ("en".equals(pref)) return false;
        Locale loc = null;
        try {
            loc = ctx.getResources().getConfiguration().getLocales().get(0);
        } catch (Exception ignored) {
        }
        if (loc == null) loc = Locale.getDefault();
        return loc != null && "vi".equals(loc.getLanguage());
    }

    /** "dark" (default, easy on the eyes), "light" (soft off-white) or "system". */
    public static String themePref(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("theme", "dark");
    }

    public static void setThemePref(Context ctx, String value) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("theme", value).apply();
    }

    /** True when the dark soft-zinc palette should be used. */
    public static boolean isDarkTheme(Context ctx) {
        String pref = themePref(ctx);
        if ("light".equals(pref)) return false;
        if ("dark".equals(pref)) return true;
        int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode != Configuration.UI_MODE_NIGHT_YES;
    }
}
