package io.github.pasze888.bilicommentfilter;

import android.content.SharedPreferences;

import io.github.libxposed.service.XposedService;

/**
 * Copies the module app's settings into the libxposed remote preference store.
 *
 * <p>The hook process reads the same store through
 * {@link io.github.libxposed.api.XposedInterface#getRemotePreferences(String)}.</p>
 */
final class RemoteSettings {
    private RemoteSettings() {
    }

    static void push(SharedPreferences local, XposedService service) {
        if (local == null || service == null) {
            return;
        }
        try {
            SharedPreferences.Editor editor = service
                    .getRemotePreferences(FilterConfig.PREFS_NAME)
                    .edit();
            editor.putBoolean(FilterConfig.KEY_ENABLED,
                    local.getBoolean(FilterConfig.KEY_ENABLED, true));
            editor.putBoolean(FilterConfig.KEY_FILTER_USERNAMES,
                    local.getBoolean(FilterConfig.KEY_FILTER_USERNAMES, false));
            editor.putString(FilterConfig.KEY_USERNAMES,
                    local.getString(FilterConfig.KEY_USERNAMES, ""));
            editor.putBoolean(FilterConfig.KEY_FILTER_KEYWORDS,
                    local.getBoolean(FilterConfig.KEY_FILTER_KEYWORDS, false));
            editor.putString(FilterConfig.KEY_KEYWORDS,
                    local.getString(FilterConfig.KEY_KEYWORDS, ""));
            editor.putBoolean(FilterConfig.KEY_FILTER_LEVEL,
                    local.getBoolean(FilterConfig.KEY_FILTER_LEVEL, false));
            editor.putInt(FilterConfig.KEY_MIN_LEVEL,
                    local.getInt(FilterConfig.KEY_MIN_LEVEL, FilterConfig.DEFAULT_MIN_LEVEL));
            editor.commit();
        } catch (Throwable ignored) {
            // Settings remain in local storage; a later bind retries the push.
        }
    }
}
