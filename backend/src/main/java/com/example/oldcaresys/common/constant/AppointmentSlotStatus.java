package com.example.oldcaresys.common.constant;

/** 预约时段状态。 */
public final class AppointmentSlotStatus {
    public static final String AVAILABLE = "AVAILABLE";
    public static final String FULL = "FULL";
    public static final String CLOSED = "CLOSED";

    public static boolean isSupported(String status) {
        return AVAILABLE.equals(status) || FULL.equals(status) || CLOSED.equals(status);
    }

    private AppointmentSlotStatus() { }
}
