package com.example.oldcaresys.common.constant;

/** 体检套餐状态。 */
public final class AppointmentPackageStatus {
    public static final String ENABLED = "ENABLED";
    public static final String DISABLED = "DISABLED";

    public static boolean isSupported(String status) {
        return ENABLED.equals(status) || DISABLED.equals(status);
    }

    private AppointmentPackageStatus() { }
}
