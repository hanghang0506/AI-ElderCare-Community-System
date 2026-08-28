package com.example.oldcaresys.common.constant;

import java.util.Set;

/** 站内消息类型白名单。 */
public final class MessageType {
    public static final String APPOINTMENT = "APPOINTMENT";
    public static final String ACTIVITY = "ACTIVITY";
    public static final String SYSTEM = "SYSTEM";
    public static final String HEALTH_REMINDER = "HEALTH_REMINDER";

    private static final Set<String> SUPPORTED_TYPES = Set.of(
            APPOINTMENT, ACTIVITY, SYSTEM, HEALTH_REMINDER);

    public static boolean isSupported(String type) {
        return type != null && SUPPORTED_TYPES.contains(type);
    }

    private MessageType() {
    }
}
