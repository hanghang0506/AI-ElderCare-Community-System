package com.example.oldcaresys.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
    String value();

    //Expression language
    /** 目标 ID SpEL：#dto.id 或 #id */
    String targetIdEl() default "";

    /** 是否记录入参（大文件上传接口可关闭） */
    boolean logArgs() default true;

    /** 是否记录返回值 */
    boolean logResult() default false;
}
