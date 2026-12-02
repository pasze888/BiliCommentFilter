package io.github.pasze888.bilicommentfilter;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import java.util.Map;

/**
 * Read-only bridge from the module app's settings to the hooked Bilibili process.
 *
 * <p>LSPosed's remote preference store is separate from the module app's normal
 * SharedPreferences. A tiny exported provider keeps the settings available to
 * the hook without requiring the libxposed service AAR (which currently needs
 * compileSdk 37).</p>
 */
public final class SettingsProvider extends ContentProvider {
    public static final String AUTHORITY = "io.github.pasze888.bilicommentfilter.settings";
    public static final String METHOD_GET_ALL = "getAll";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (!METHOD_GET_ALL.equals(method)) {
            return null;
        }
        Context context = getContext();
        if (context == null) {
            return Bundle.EMPTY;
        }
        SharedPreferences prefs = context.getSharedPreferences(FilterConfig.PREFS_NAME, Context.MODE_PRIVATE);
        Bundle result = new Bundle();
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Boolean) {
                result.putBoolean(entry.getKey(), (Boolean) value);
            } else if (value instanceof Integer) {
                result.putInt(entry.getKey(), (Integer) value);
            } else if (value instanceof Long) {
                result.putLong(entry.getKey(), (Long) value);
            } else if (value instanceof String) {
                result.putString(entry.getKey(), (String) value);
            }
        }
        return result;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
