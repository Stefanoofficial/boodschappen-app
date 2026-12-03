package com.mijnboodschappen.app;

import android.content.Context;
import java.util.Locale;

/** Taal van de app (nl of en) voor teksten in Android-meldingen. De app zelf geeft de keuze door. */
final class Lang {
    private static final String PREFS = "mb_lang";

    private Lang() {}

    static void set(Context c, String lang) {
        if (c == null || lang == null) return;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", lang).apply();
    }

    static boolean en(Context c) {
        String l = null;
        try { l = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", null); } catch (Exception ignored) {}
        if (l == null) l = Locale.getDefault().getLanguage().startsWith("nl") ? "nl" : "en";
        return "en".equals(l);
    }

    static String t(Context c, String nl, String en) {
        return en(c) ? en : nl;
    }
}
