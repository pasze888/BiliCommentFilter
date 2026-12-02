package io.github.pasze888.bilicommentfilter;

import android.util.Log;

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
        commentFilterHook = new CommentFilterHook(this);
        int count = commentFilterHook.install(param.getDefaultClassLoader());
        log(Log.INFO, TAG, "package loaded: " + packageName + ", hooks=" + count);
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (!isTargetPackage(param.getPackageName())) {
            return;
        }
        if (commentFilterHook == null) {
            commentFilterHook = new CommentFilterHook(this);
        }
        int count = commentFilterHook.install(param.getClassLoader());
        if (count > 0) {
            log(Log.INFO, TAG, "package ready: additional hooks=" + count);
        }
    }

    private static boolean isTargetPackage(String packageName) {
        return "tv.danmaku.bili".equals(packageName)
                || "tv.danmaku.bilj".equals(packageName)
                || "com.bilibili.app.in".equals(packageName);
    }
}
