package com.timeron.brainstorm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Translations of the user interface. The English text is the key: {@code tr("Save")} returns it as it is
 * in English, or its translation from {@code i18n/<lang>.tsv} (English text, a tab, the translation; one per
 * line; {@code \n} and {@code \t} escapes allowed). Missing translations fall back to English.
 */
public final class I18n {
    public static final String EN = "en", PL = "pl";
    private static final String KEY = "language";
    private static final Map<String, String> TABLE = new HashMap<>();
    private static String lang;

    static {
        String saved = AppSettings.getString(KEY, null);
        setLanguage(saved != null ? saved : "pl".equals(Locale.getDefault().getLanguage()) ? PL : EN, false);
    }

    private I18n() {
    }

    /** The current language: {@link #EN} or {@link #PL}. */
    public static String language() {
        return lang;
    }

    /** Switches the language and remembers it for the next start. */
    public static void setLanguage(String language) {
        setLanguage(language, true);
    }

    private static void setLanguage(String language, boolean save) {
        lang = PL.equals(language) ? PL : EN;
        TABLE.clear();
        if (!EN.equals(lang)) load(lang);
        if (save) AppSettings.setString(KEY, lang);
    }

    /** The text in the current language. */
    public static String tr(String english) {
        if (english == null) return null;
        String t = TABLE.get(english);
        return t == null ? english : t;
    }

    /** {@link String#format} of the translated pattern. */
    public static String trf(String englishPattern, Object... args) {
        return String.format(Locale.ROOT, tr(englishPattern), args);
    }

    /**
     * A count with its noun: {@code plural(n, "%d picture", "%d pictures")}. A Polish translation of the plural
     * pattern may hold two forms separated by "|": for 2–4 (22–24…) and for 5+ ("%d obrazy|%d obrazów").
     */
    public static String plural(int n, String one, String many) {
        return plural(n, one, many, new Object[0]);
    }

    /** As {@link #plural(int, String, String)} with more arguments after the count ({@code %2$s}…). */
    public static String plural(int n, String one, String many, Object... more) {
        Object[] args = new Object[more.length + 1];
        args[0] = n;
        System.arraycopy(more, 0, args, 1, more.length);
        if (n == 1) return trf(one, args);
        String t = tr(many);
        int bar = t.indexOf('|');
        if (bar >= 0) {
            int u = n % 10, t100 = n % 100;
            boolean few = u >= 2 && u <= 4 && (t100 < 12 || t100 > 14);
            t = few ? t.substring(0, bar) : t.substring(bar + 1);
        }
        return String.format(Locale.ROOT, t, args);
    }

    private static void load(String language) {
        try (InputStream in = I18n.class.getResourceAsStream("/com/timeron/brainstorm/i18n/" + language + ".tsv")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                TABLE.put(unescape(line.substring(0, tab)), unescape(line.substring(tab + 1)));
            }
        } catch (IOException ignored) {
            // English stays
        }
    }

    private static String unescape(String s) {
        return s.replace("\\n", "\n").replace("\\t", "\t");
    }
}
