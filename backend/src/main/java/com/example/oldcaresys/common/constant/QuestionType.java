package com.example.oldcaresys.common.constant;

/** 问卷题型。 */
public enum QuestionType {
    SINGLE,
    MULTIPLE,
    TEXT;

    public static QuestionType parse(String value) {
        return value == null ? null : valueOf(value.trim().toUpperCase());
    }
}
