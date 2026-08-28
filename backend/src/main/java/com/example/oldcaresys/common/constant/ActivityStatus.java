package com.example.oldcaresys.common.constant;

import java.util.List;
import java.util.Set;

/** 活动状态及允许的单向流转顺序。 */
public final class ActivityStatus {

    public static final String DRAFT = "DRAFT";
    // 数据库和既有设计使用 REGISTRATING，本阶段保持兼容，不另造 REGISTERING 状态。
    public static final String REGISTRATING = "REGISTRATING";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String ENDED = "ENDED";

    private static final List<String> ORDER = List.of(DRAFT, REGISTRATING, IN_PROGRESS, ENDED);
    private static final Set<String> SUPPORTED = Set.copyOf(ORDER);

    public static boolean isSupported(String status) {
        return status != null && SUPPORTED.contains(status);
    }

    /**
     * 状态通常只向前推进一步；管理员错过活动时间时，允许把“报名中”直接收口为“已结束”。
     * 这样既禁止状态倒退，也避免活动永久卡在报名中。
     */
    public static boolean canTransit(String from, String to) {
        if (!isSupported(from) || !isSupported(to)) {
            return false;
        }
        return ORDER.indexOf(to) == ORDER.indexOf(from) + 1
                || (REGISTRATING.equals(from) && ENDED.equals(to));
    }

    private ActivityStatus() {
    }
}
