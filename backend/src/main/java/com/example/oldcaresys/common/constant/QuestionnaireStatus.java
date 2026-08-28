package com.example.oldcaresys.common.constant;

import java.util.Set;

/** 健康问卷生命周期。 */
public final class QuestionnaireStatus {
    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String OFFLINE = "OFFLINE";
    private static final Set<String> ALL = Set.of(DRAFT, PUBLISHED, OFFLINE);

    public static boolean isSupported(String value) {
        return value != null && ALL.contains(value);
    }

    private QuestionnaireStatus() {
    }
}
