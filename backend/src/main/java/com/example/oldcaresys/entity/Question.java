package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评测题目表
 */
@Data
public class Question {
    /** 题目 ID */
    private Long id;
    /** 问卷 ID */
    private Long questionnaireId;
    /** 题目内容 */
    private String content;
    /** 类型：SINGLE 单选/MULTIPLE 多选/TEXT 文本 */
    private String type;
    /** 选项 JSON 数组，如 ["A.选项1","B.选项2"] */
    private String options;
    /** 排序号 */
    private Integer sortOrder;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
