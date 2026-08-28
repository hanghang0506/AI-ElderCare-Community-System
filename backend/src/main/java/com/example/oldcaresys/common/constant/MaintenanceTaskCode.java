package com.example.oldcaresys.common.constant;

import java.util.Set;

/** 允许管理员手动执行的数据维护任务白名单。 */
public final class MaintenanceTaskCode {
    public static final String POINTS_EXPIRATION = "POINTS_EXPIRATION";
    public static final String AI_MESSAGE_CLEANUP = "AI_MESSAGE_CLEANUP";
    public static final String APPOINTMENT_ARCHIVE = "APPOINTMENT_ARCHIVE";
    public static final String REFRESH_TOKEN_CLEANUP = "REFRESH_TOKEN_CLEANUP";
    public static final String APPOINTMENT_REMINDER = "APPOINTMENT_REMINDER";

    public static final Set<String> ALL = Set.of(
            POINTS_EXPIRATION, AI_MESSAGE_CLEANUP, APPOINTMENT_ARCHIVE,
            REFRESH_TOKEN_CLEANUP, APPOINTMENT_REMINDER);

    private MaintenanceTaskCode() {
    }
}
