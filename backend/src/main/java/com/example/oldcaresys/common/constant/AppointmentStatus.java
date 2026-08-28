package com.example.oldcaresys.common.constant;

/** 预约状态及允许的管理端状态流转。 */
public final class AppointmentStatus {
    public static final String PENDING = "PENDING";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELED = "CANCELED";
    public static final String COMPLETED = "COMPLETED";

    public static boolean isSupported(String status) {
        return PENDING.equals(status) || CONFIRMED.equals(status)
                || CANCELED.equals(status) || COMPLETED.equals(status);
    }

    public static boolean canAdminTransit(String current, String target) {
        return PENDING.equals(current) && CONFIRMED.equals(target)
                || CONFIRMED.equals(current) && COMPLETED.equals(target);
    }

    private AppointmentStatus() { }
}
