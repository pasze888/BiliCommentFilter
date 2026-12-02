package io.github.pasze888.bilicommentfilter;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Immutable snapshot of the module settings.
 *
 * <p>Stored values are plain strings so the same keys can be used in the
 * module app's SharedPreferences and in the libxposed remote store.</p>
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
