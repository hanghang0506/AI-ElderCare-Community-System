package com.example.oldcaresys.common.constant;

/**
 * Redis Key 规范：统一前缀、TTL 和 key 拼接，业务代码禁止手写 key 字符串。
 * 约定：Redis 只做缓存、验证码、Token 黑名单、限流计数，主数据一律存 MySQL。
 */
public final class RedisKey {

    /** 图形验证码：captcha:{id} */
    public static final String CAPTCHA = "captcha:";
    /** 邮箱验证码：email:captcha:{email} */
    public static final String EMAIL_CAPTCHA = "email:captcha:";
    /** 邮箱验证码冷却：email:cooldown:{email} */
    public static final String EMAIL_CAPTCHA_COOLDOWN = "email:cooldown:";
    /** 邮箱验证码每日次数：email:captcha:day:{phone}:{yyyyMMdd} */
    public static final String EMAIL_CAPTCHA_DAILY = "email:captcha:day:";
    /** 单 Token 黑名单：jwt:blacklist:{jti} */
    public static final String TOKEN_BLACKLIST = "jwt:blacklist:";
    /** Token 生效时间线：jwt:valid-after:{userId}，早于该时间签发的 Token 无效 */
    public static final String TOKEN_VALID_AFTER = "jwt:valid-after:";
    /** 会员禁用标记：无 TTL，只有管理员重新启用时删除。 */
    public static final String USER_DISABLED = "jwt:user-disabled:";
    /** 接口限流：rl:{场景}:{维度} */
    public static final String RATE_LIMIT = "rl:";
    /** 登录密码失败计数：rl:login:fail:{phone} */
    public static final String LOGIN_FAILURE = "rl:login:fail:";
    /** 登录手机号锁定：rl:login:lock:{phone} */
    public static final String LOGIN_LOCK = "rl:login:lock:";
    /** 热点缓存：cache:{业务名}:{id} */
    public static final String CACHE = "cache:";

    /** 图形验证码 TTL：10 分钟 */
    public static final long CAPTCHA_TTL_SECONDS = 10 * 60;
    /** 邮箱验证码 TTL：5 分钟 */
    public static final long EMAIL_CAPTCHA_TTL_SECONDS = 5 * 60;
    /** 邮箱验证码发送冷却：30 秒 */
    public static final long EMAIL_CAPTCHA_COOLDOWN_SECONDS = 30;
    /** 同一手机号每天最多发送 10 次邮箱验证码 */
    public static final int EMAIL_CAPTCHA_DAILY_LIMIT = 10;
    /** Token 生效时间线 TTL：7 天；旧 Access Token 实际会在 2 小时后自然过期 */
    public static final long TOKEN_VALID_AFTER_TTL_SECONDS = 7 * 24 * 60 * 60;
    /** 热点缓存默认 TTL：1 小时 */
    public static final long CACHE_TTL_SECONDS = 60 * 60;
    /** 限流计数默认 TTL：1 分钟 */
    public static final long RATE_LIMIT_TTL_SECONDS = 60;
    /** 密码失败计数保留时间：30 分钟 */
    public static final long LOGIN_FAILURE_TTL_SECONDS = 30 * 60;
    /** 密码连续错误 5 次后的锁定时间：30 分钟 */
    public static final long LOGIN_LOCK_TTL_SECONDS = 30 * 60;

    private RedisKey() {
    }

    public static String captcha(String id) {
        return CAPTCHA + id;
    }

    public static String emailCaptcha(String email) {
        return EMAIL_CAPTCHA + email;
    }

    public static String emailCaptchaCooldown(String email) {
        return EMAIL_CAPTCHA_COOLDOWN + email;
    }

    public static String emailCaptchaDaily(String phone, String yyyyMMdd) {
        return EMAIL_CAPTCHA_DAILY + phone + ":" + yyyyMMdd;
    }

    public static String tokenBlacklist(String jti) {
        return TOKEN_BLACKLIST + jti;
    }

    public static String tokenValidAfter(Long userId) {
        return TOKEN_VALID_AFTER + userId;
    }

    public static String userDisabled(Long userId) {
        return USER_DISABLED + userId;
    }

    public static String rateLimit(String scene, String dimension) {
        return RATE_LIMIT + scene + ":" + dimension;
    }

    public static String loginFailure(String phone) {
        return LOGIN_FAILURE + phone;
    }

    public static String loginLock(String phone) {
        return LOGIN_LOCK + phone;
    }

    public static String cache(String business, Object id) {
        return CACHE + business + ":" + id;
    }
}
