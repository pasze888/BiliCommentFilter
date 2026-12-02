package io.github.pasze888.bilicommentfilter;

import android.app.Application;
import android.content.SharedPreferences;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/**
 * Holds the libxposed service handle used to write the shared configuration
 * store that the hooked Bilibili process reads.
 */
public final class ModuleApplication extends Application implements XposedServiceHelper.OnServiceListener {
    private static volatile XposedService service;

    public static XposedService getService() {
        return service;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        XposedServiceHelper.registerListener(this);
    }

    @Override
    public void onServiceBind(XposedService boundService) {
        service = boundService;
        try {
            SharedPreferences prefs = getSharedPreferences(FilterConfig.PREFS_NAME, MODE_PRIVATE);
            RemoteSettings.push(prefs, boundService);
        } catch (Throwable ignored) {
            // A later bind or save retries the push.
        }
    }

    @Override
    public void onServiceDied(XposedService deadService) {
        if (service == deadService) {
            service = null;
        }
    }
}
