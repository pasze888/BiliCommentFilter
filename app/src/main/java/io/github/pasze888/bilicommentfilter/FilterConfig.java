package io.github.pasze888.bilicommentfilter;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Immutable snapshot of the module settings.
 *
 * <p>Stored values are plain strings so they can be read through the libxposed
 * remote preference bridge from the Bilibili process.</p>
 */
public final class FilterConfig {
    public static final String PREFS_NAME = "bili_comment_filter";

    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_FILTER_USERNAMES = "filter_usernames";
    public static final String KEY_USERNAMES = "usernames";
    public static final String KEY_FILTER_KEYWORDS = "filter_keywords";
    public static final String KEY_KEYWORDS = "keywords";
    public static final String KEY_FILTER_LEVEL = "filter_level";
    public static final String KEY_MIN_LEVEL = "min_level";

    public static final int DEFAULT_MIN_LEVEL = 3;

    public final boolean enabled;
    public final boolean filterUsernames;
    public final Set<String> usernames;
    public final boolean filterKeywords;
    public final List<String> keywords;
    public final boolean filterLevel;
    public final int minLevel;

    private FilterConfig(
            boolean enabled,
            boolean filterUsernames,
            Set<String> usernames,
            boolean filterKeywords,
            List<String> keywords,
            boolean filterLevel,
            int minLevel
    ) {
        this.enabled = enabled;
        this.filterUsernames = filterUsernames;
        this.usernames = usernames;
        this.filterKeywords = filterKeywords;
        this.keywords = keywords;
        this.filterLevel = filterLevel;
        this.minLevel = minLevel;
    }

    public static FilterConfig load(SharedPreferences prefs) {
        if (prefs == null) {
            return defaults();
        }
        return new FilterConfig(
                prefs.getBoolean(KEY_ENABLED, true),
                prefs.getBoolean(KEY_FILTER_USERNAMES, false),
                Collections.unmodifiableSet(parseNames(prefs.getString(KEY_USERNAMES, ""))),
                prefs.getBoolean(KEY_FILTER_KEYWORDS, false),
                Collections.unmodifiableList(parseKeywords(prefs.getString(KEY_KEYWORDS, ""))),
                prefs.getBoolean(KEY_FILTER_LEVEL, false),
                Math.max(1, Math.min(6, prefs.getInt(KEY_MIN_LEVEL, DEFAULT_MIN_LEVEL)))
        );
    }

    public static FilterConfig loadFromProvider(Context context) {
        if (context == null) {
            context = currentApplication();
        }
        if (context == null) {
            return defaults();
        }
        try {
            Bundle bundle = context.getContentResolver().call(
                    Uri.parse("content://" + SettingsProvider.AUTHORITY),
                    SettingsProvider.METHOD_GET_ALL,
                    null,
                    null
            );
            return fromBundle(bundle);
        } catch (Throwable ignored) {
            return defaults();
        }
    }

    public static FilterConfig fromBundle(Bundle bundle) {
        if (bundle == null) {
            return defaults();
        }
        return new FilterConfig(
                bundle.getBoolean(KEY_ENABLED, true),
                bundle.getBoolean(KEY_FILTER_USERNAMES, false),
                Collections.unmodifiableSet(parseNames(bundle.getString(KEY_USERNAMES, ""))),
                bundle.getBoolean(KEY_FILTER_KEYWORDS, false),
                Collections.unmodifiableList(parseKeywords(bundle.getString(KEY_KEYWORDS, ""))),
                bundle.getBoolean(KEY_FILTER_LEVEL, false),
                Math.max(1, Math.min(6, bundle.getInt(KEY_MIN_LEVEL, DEFAULT_MIN_LEVEL)))
        );
    }

    public static FilterConfig defaults() {
        return new FilterConfig(
                true,
                false,
                Collections.emptySet(),
                false,
                Collections.emptyList(),
                false,
                DEFAULT_MIN_LEVEL
        );
    }

    public boolean hasActiveFilter() {
        return enabled && (
                (filterUsernames && !usernames.isEmpty())
                        || (filterKeywords && !keywords.isEmpty())
                        || filterLevel
        );
    }

    private static Context currentApplication() {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method method = activityThread.getDeclaredMethod("currentApplication");
            method.setAccessible(true);
            Object application = method.invoke(null);
            return application instanceof Context ? (Context) application : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Set<String> parseNames(String raw) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String line : splitLines(raw)) {
            result.add(line.toLowerCase(Locale.ROOT));
        }
        return result;
    }

    private static List<String> parseKeywords(String raw) {
        List<String> result = new ArrayList<>();
        for (String keyword : splitLines(raw)) {
            result.add(keyword.toLowerCase(Locale.ROOT));
        }
        return result;
    }

    private static List<String> splitLines(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String token : raw.split("[\\r\\n,，;；]+")) {
            String value = token.trim();
            if (!value.isEmpty()) {
                result.add(value);
            }
        }
        return result;
    }
}
