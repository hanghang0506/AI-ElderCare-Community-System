package com.example.oldcaresys.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveDataSanitizerTest {
    private final SensitiveDataSanitizer sanitizer = new SensitiveDataSanitizer();

    @Test
    void removesDirectIdentifiersFromAiCopy() {
        String source = "电话13812345678，邮箱test@example.com，身份证110101195001011234，血压145/92";
        String value = sanitizer.sanitize(source);

        assertFalse(value.contains("13812345678"));
        assertFalse(value.contains("test@example.com"));
        assertFalse(value.contains("110101195001011234"));
        assertTrue(value.contains("145/92"));
    }
}
