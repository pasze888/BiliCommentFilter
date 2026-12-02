package io.github.pasze888.bilicommentfilter;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.libxposed.api.XposedInterface;

/**
 * Hooks the reply lists returned by Bilibili's comment protobuf classes.
 *
 * <p>Filtering happens before the UI receives the list. A reply is removed if
 * its author name matches the username list, its message contains a keyword,
 * or its author level is below the configured minimum.</p>
 */
final class CommentFilterHook {
    private static final String TAG = "BiliCommentFilter";

    private static final String[] TARGET_CLASSES = {
            "com.bapis.bilibili.main.community.reply.v1.MainListReply",
            "com.bapis.bilibili.main.community.reply.v1.ReplyInfo",
            "com.bapis.bilibili.main.community.reply.v1.DetailListReply",
            "com.bapis.bilibili.main.community.reply.v1.DialogListReply",
            "com.bapis.bilibili.main.community.reply.v1.FoldListResp",
            "com.bapis.bilibili.main.community.reply.v1.HotspotPageResp",
            "com.bapis.bilibili.main.community.reply.v1.ReplyInfoReply",
            "com.bapis.bilibili.main.community.reply.v1.KMainListReply",
            "com.bapis.bilibili.main.community.reply.v1.KReplyInfo",
            "com.bapis.bilibili.main.community.reply.v1.KDetailListReply",
            "com.bapis.bilibili.main.community.reply.v1.KDialogListReply",
            "com.bapis.bilibili.main.community.reply.v1.KFoldListResp",
            "com.bapis.bilibili.main.community.reply.v1.KHotspotPageResp",
            "com.bapis.bilibili.main.community.reply.v1.KReplyInfoReply",
    };

    private static final Set<String> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final Map<String, Optional<Method>> METHOD_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Optional<Field>> FIELD_CACHE = new ConcurrentHashMap<>();
    private static final AtomicInteger LIST_LOG = new AtomicInteger();
    private static final AtomicInteger REPLY_LOG = new AtomicInteger();

    private final XposedInterface xposed;
    private final ConfigCache configCache;

    CommentFilterHook(XposedInterface xposed, Context hostContext) {
        this.xposed = xposed;
        this.configCache = new ConfigCache(hostContext);
    }

    int install(ClassLoader classLoader) {
        if (classLoader == null) {
            return 0;
        }
        int count = 0;
        for (String className : TARGET_CLASSES) {
            Class<?> type = loadClass(classLoader, className);
            if (type == null) {
                continue;
            }
            for (Method method : type.getDeclaredMethods()) {
                if (!isReplyListGetter(method)) {
                    continue;
                }
                String key = type.getName() + "#" + method.getName();
                if (!INSTALLED.add(key)) {
                    continue;
                }
                try {
                    method.setAccessible(true);
                    xposed.hook(method)
                            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                            .intercept(chain -> {
                                Object result = chain.proceed();
                                return filterReplyList(result);
                            });
                    count++;
                    log("hooked " + key);
                } catch (Throwable throwable) {
                    INSTALLED.remove(key);
                    log("hook failed: " + key + " (" + throwable.getClass().getSimpleName() + ")");
                }
            }
        }
        return count;
    }

    private Object filterReplyList(Object value) {
        if (!(value instanceof List<?>)) {
            return value;
        }
        FilterConfig config = configCache.get();
        List<?> original = (List<?>) value;
        if (LIST_LOG.getAndIncrement() < 20) {
            log("list class=" + value.getClass().getName()
                    + ", size=" + original.size()
                    + ", enabled=" + config.enabled
                    + ", users=" + config.filterUsernames + "/" + config.usernames.size()
                    + ", keywords=" + config.filterKeywords + "/" + config.keywords.size()
                    + ", level=" + config.filterLevel + "/" + config.minLevel);
        }
        if (!config.hasActiveFilter()) {
            return value;
        }
        ArrayList<Object> kept = new ArrayList<>(original.size());
        boolean changed = false;
        for (Object item : original) {
            if (item == null || !shouldHide(item, config)) {
                kept.add(item);
            } else {
                changed = true;
            }
        }
        return changed ? kept : value;
    }

    private boolean shouldHide(Object reply, FilterConfig config) {
        if (REPLY_LOG.getAndIncrement() < 10) {
            log("reply class=" + reply.getClass().getName()
                    + ", name=" + readUserName(reply)
                    + ", message=" + readMessage(reply)
                    + ", level=" + readAuthorLevel(reply));
        }
        if (config.filterUsernames && !config.usernames.isEmpty()) {
            String name = readUserName(reply);
            if (name != null && config.usernames.contains(name.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        if (config.filterKeywords && !config.keywords.isEmpty()) {
            String message = readMessage(reply);
            if (message != null) {
                String lowerMessage = message.toLowerCase(Locale.ROOT);
                for (String keyword : config.keywords) {
                    if (lowerMessage.contains(keyword)) {
                        return true;
                    }
                }
            }
        }

        if (config.filterLevel) {
            Integer level = readAuthorLevel(reply);
            if (level != null && level < config.minLevel) {
                return true;
            }
        }
        return false;
    }

    private static boolean isReplyListGetter(Method method) {
        if (method.getParameterCount() != 0 || !List.class.isAssignableFrom(method.getReturnType())) {
            return false;
        }
        String name = method.getName();
        return "getRepliesList".equals(name)
                || "getReplies".equals(name)
                || "getReplyList".equals(name)
                || "getTopReplies".equals(name);
    }

    private static Class<?> loadClass(ClassLoader classLoader, String name) {
        try {
            return Class.forName(name, false, classLoader);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String readUserName(Object reply) {
        Object member = invokeNoArg(reply, "getMember");
        if (member == null) {
            member = readField(reply, "member_", "member");
        }
        if (member == null) {
            return null;
        }
        Object name = invokeNoArg(member, "getName");
        if (name == null) {
            name = invokeNoArg(member, "getUname");
        }
        if (name == null) {
            name = readField(member, "name_", "name");
        }
        return name == null ? null : String.valueOf(name);
    }

    private static String readMessage(Object reply) {
        Object content = invokeNoArg(reply, "getContent");
        if (content == null) {
            content = readField(reply, "content_", "content");
        }
        if (content == null) {
            return null;
        }
        Object message = invokeNoArg(content, "getMessage");
        if (message == null) {
            message = readField(content, "message_", "message");
        }
        return message == null ? null : String.valueOf(message);
    }

    private static Integer readAuthorLevel(Object reply) {
        Object member = invokeNoArg(reply, "getMember");
        if (member == null) {
            member = readField(reply, "member_", "member");
        }
        if (member == null) {
            return null;
        }

        Object flatLevel = invokeNoArg(member, "getLevel");
        if (flatLevel instanceof Number && ((Number) flatLevel).intValue() > 0) {
            return ((Number) flatLevel).intValue();
        }

        Object levelInfo = invokeNoArg(member, "getLevelInfo");
        if (levelInfo == null) {
            levelInfo = readField(member, "levelInfo_", "levelInfo");
        }
        if (levelInfo != null) {
            Object current = invokeNoArg(levelInfo, "getCurrentLevel");
            if (current instanceof Number) {
                return ((Number) current).intValue();
            }
        }

        Object flatField = readField(member, "level_", "level");
        if (flatField instanceof Number) {
            return ((Number) flatField).intValue();
        }
        return null;
    }

    private static Object invokeNoArg(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        Method method = findMethod(target.getClass(), methodName);
        if (method == null) {
            return null;
        }
        try {
            return method.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object readField(Object target, String... names) {
        if (target == null) {
            return null;
        }
        for (String name : names) {
            Field field = findField(target.getClass(), name);
            if (field == null) {
                continue;
            }
            try {
                return field.get(target);
            } catch (Throwable ignored) {
                // Try the next field name.
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> type, String name) {
        String key = type.getName() + "#" + name;
        Optional<Method> cached = METHOD_CACHE.get(key);
        if (cached != null) {
            return cached.orElse(null);
        }
        Method found = null;
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    found = method;
                    break;
                }
            }
            if (found != null) {
                break;
            }
        }
        if (found == null) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    found = method;
                    break;
                }
            }
        }
        if (found != null) {
            try {
                found.setAccessible(true);
            } catch (Throwable ignored) {
                // Keep the method; invocation may still work.
            }
        }
        METHOD_CACHE.put(key, Optional.ofNullable(found));
        return found;
    }

    private static Field findField(Class<?> type, String name) {
        String key = type.getName() + "#" + name;
        Optional<Field> cached = FIELD_CACHE.get(key);
        if (cached != null) {
            return cached.orElse(null);
        }
        Field found = null;
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                found = current.getDeclaredField(name);
                break;
            } catch (NoSuchFieldException ignored) {
                // Continue up the hierarchy.
            }
        }
        if (found != null) {
            try {
                found.setAccessible(true);
            } catch (Throwable ignored) {
                // Keep the field; access may still work.
            }
        }
        FIELD_CACHE.put(key, Optional.ofNullable(found));
        return found;
    }

    private void log(String message) {
        try {
            xposed.log(Log.INFO, TAG, message);
        } catch (Throwable ignored) {
            // Logging must never break a hook.
        }
    }

    private static final class ConfigCache {
        private final Context hostContext;
        private volatile FilterConfig value;
        private volatile long loadedAt;

        ConfigCache(Context hostContext) {
            this.hostContext = hostContext;
            this.value = FilterConfig.loadFromProvider(hostContext);
            this.loadedAt = SystemClock.elapsedRealtime();
        }

        FilterConfig get() {
            long now = SystemClock.elapsedRealtime();
            if (now - loadedAt >= 1000L) {
                synchronized (this) {
                    if (now - loadedAt >= 1000L) {
                        value = FilterConfig.loadFromProvider(hostContext);
                        loadedAt = now;
                    }
                }
            }
            return value;
        }
    }
}
