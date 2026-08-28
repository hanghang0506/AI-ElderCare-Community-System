package com.example.oldcaresys.util;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 只清理发送给第三方 AI 的明显身份信息；MySQL 中仍保存用户提交的原始内容。
 * 健康指标属于业务必需数据，不在这里删除。
 */
@Component
public class SensitiveDataSanitizer {
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)1[3-9]\\d{9}(?!\\d)");
    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern ID_CARD = Pattern.compile(
            "(?<!\\d)\\d{17}[0-9Xx](?!\\d)");

    public String sanitize(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        String sanitized = ID_CARD.matcher(content).replaceAll("[身份证号已隐藏]");
        sanitized = PHONE.matcher(sanitized).replaceAll("[手机号已隐藏]");
        sanitized = EMAIL.matcher(sanitized).replaceAll("[邮箱已隐藏]");
        return sanitized;
    }
}
