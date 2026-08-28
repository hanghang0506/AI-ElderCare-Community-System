package com.example.oldcaresys.util;

import com.example.oldcaresys.entity.User;

/**
 * 当前登录用户上下文：用 ThreadLocal 在本次请求内传递用户信息。
 * 拦截器写入，请求结束必须 remove，防止线程复用串数据。
 */
public final class AudienceUtils {

    private static final ThreadLocal<User> STORAGE = new ThreadLocal<>();

    private AudienceUtils() {

    }

    /** 保存当前用户 */
    public static void save(User user) {
        STORAGE.set(user);
    }

    /** 获取当前用户，未登录时为 null */
    public static User get() {
        return STORAGE.get();
    }

    /** 请求结束清理 */
    public static void remove() {
        STORAGE.remove();
    }
}
