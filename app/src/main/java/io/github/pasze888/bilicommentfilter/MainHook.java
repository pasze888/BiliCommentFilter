package io.github.pasze888.bilicommentfilter;

import android.content.Context;
import android.util.Log;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * libxposed API 102 entry point.
 */
public final class MainHook extends XposedModule {
    private static final String TAG = "BiliCommentFilter";

    private CommentFilterHook commentFilterHook;

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        log(Log.INFO, TAG, "module loaded, api=" + getApiVersion()
                + ", framework=" + getFrameworkName());
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        String packageName = param.getPackageName();
        if (!isTargetPackage(packageName)) {
            return;
        }
        Context context = hostContext();
        if (context == null) {
            log(Log.WARN, TAG, "package loaded without host context; waiting for package ready");
            return;
        }
        commentFilterHook = new CommentFilterHook(this, context);
        int count = commentFilterHook.install(param.getDefaultClassLoader());
        log(Log.INFO, TAG, "package loaded: " + packageName + ", hooks=" + count);
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (!isTargetPackage(param.getPackageName())) {
            return;
        }
        if (commentFilterHook == null) {
            commentFilterHook = new CommentFilterHook(this, hostContext());
        }
        int count = commentFilterHook.install(param.getClassLoader());
        if (count > 0) {
            log(Log.INFO, TAG, "package ready: additional hooks=" + count);
        }
    }

    private Context hostContext() {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            Method method = activityThread.getDeclaredMethod("currentApplication");
            method.setAccessible(true);
            Object application = method.invoke(null);
            return application instanceof Context ? (Context) application : null;
        } catch (Throwable throwable) {
            log(Log.WARN, TAG, "host application unavailable: " + throwable.getMessage());
            return null;
        }
    }

    private static boolean isTargetPackage(String packageName) {
        return "tv.danmaku.bili".equals(packageName)
                || "tv.danmaku.bilj".equals(packageName)
                || "com.bilibili.app.in".equals(packageName);
    }
}
