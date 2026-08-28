package com.example.oldcaresys.common.constant;

import java.util.Set;

/**
 * 系统配置键，业务代码统一引用常量，避免散落字符串和拼写错误。
 */
public final class SysConfigKey {

    public static final String AI_CHAT_SYSTEM_PROMPT = "ai_chat_system_prompt";
    public static final String REGISTER_BONUS_POINTS = "register_bonus_points";
    public static final String CHECKIN_BONUS_POINTS = "checkin_bonus_points";
    public static final String ASSESSMENT_BONUS_POINTS = "assessment_bonus_points";
    public static final String POINTS_VALIDITY_DAYS = "points_validity_days";
    public static final String HEALTH_ASSESSMENT_MIN_SCORE = "health_assessment_min_score";
    public static final String ACCESS_TOKEN_EXPIRE_HOURS = "access_token_expire_hours";
    public static final String REFRESH_TOKEN_EXPIRE_DAYS = "refresh_token_expire_days";

    /**
     * 当前系统支持的配置键。未知 key 在进入缓存和数据库前直接拒绝，作为缓存穿透的基础防护。
     */
    public static final Set<String> SUPPORTED_KEYS = Set.of(
            AI_CHAT_SYSTEM_PROMPT,
            REGISTER_BONUS_POINTS,
            CHECKIN_BONUS_POINTS,
            ASSESSMENT_BONUS_POINTS,
            POINTS_VALIDITY_DAYS,
            HEALTH_ASSESSMENT_MIN_SCORE,
            ACCESS_TOKEN_EXPIRE_HOURS,
            REFRESH_TOKEN_EXPIRE_DAYS
    );

    public static boolean isSupported(String configKey) {
        return configKey != null && SUPPORTED_KEYS.contains(configKey);
    }

    private SysConfigKey() {
    }
}
