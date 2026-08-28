package com.example.oldcaresys.common.constant;

/** 活动报名关系状态；取消保留业务痕迹，重新报名时复用同一条唯一关系。 */
public final class ActivityRegistrationStatus {
    public static final String REGISTERED = "REGISTERED";
    public static final String CANCELLED = "CANCELLED";

    private ActivityRegistrationStatus() {
    }
}
