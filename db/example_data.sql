-- =============================================================
-- AI 智能养老社区管理系统 - 示例数据插入脚本
-- 本文件只包含 INSERT 语句，不包含任何 DDL。
-- 适用：MySQL 8.0+，需先执行数据库表结构 DDL。
--
-- 说明：
-- 1. 使用 INSERT IGNORE + 显式 ID，可重复执行；
--    已存在相同主键或唯一键的数据会自动跳过。
-- 2. refresh_token 为运行期敏感数据，不预置示例记录，
--    登录成功后由系统写入。
-- 3. ai_conversation_message 未显式插入 status 字段，
--    表结构有默认值时可正常落库；没有该字段也兼容。
--
-- 预置账号（密码均为 Test@123456，管理员为 Admin@123456）：
--   13800000000 / Admin@123456 系统管理员
--   13800138000 / Test@123456  测试会员
--   13800138001 / Test@123456  演示会员-张桂芳
--   13800138002 / Test@123456  演示会员-李建国
--   13800138003 / Test@123456  演示会员-王秀英
-- =============================================================

SET NAMES utf8mb4;

-- -------------------------------------------------------------
-- 系统配置
-- -------------------------------------------------------------
INSERT IGNORE INTO sys_config
  (id, config_key, config_value, description)
VALUES
  (1, 'ai_chat_system_prompt', '你是一位专业的健康顾问，请用亲切、易懂的语言回答用户的健康问题。', 'AI 对话系统提示词'),
  (2, 'register_bonus_points', '100', '注册赠送积分'),
  (3, 'checkin_bonus_points', '50', '活动签到赠送积分'),
  (4, 'assessment_bonus_points', '20', '完成健康评测赠送积分'),
  (5, 'points_validity_days', '365', '积分有效期（天）'),
  (6, 'health_assessment_min_score', '60', '健康评测及格分数线'),
  (7, 'access_token_expire_hours', '2', 'Access Token 有效期（小时）'),
  (8, 'refresh_token_expire_days', '7', 'Refresh Token 有效期（天）');

-- -------------------------------------------------------------
-- 用户
-- -------------------------------------------------------------
INSERT IGNORE INTO `user`
  (id, phone, password, real_name, gender, birth_date, height, emergency_contact, member_level, points, status, role)
VALUES
  (1, '13800000000', 'MU3/zXr3qPpKG/mZZy/Q+UwEQ51zwksjDdmpCJ1b1sFz3Eqj4AGRLwnR567TbcfD', '系统管理员', NULL, NULL, NULL, NULL, 'PLATINUM', 99999, 'ENABLED', 'ADMIN'),
  (2, '13800138000', 'zSyoKVyHP6b6vFnUrMz6F1X12yJzaVzX9eOhddbKXHa8iJys0DHtSEMEDuSOADec', '测试用户', NULL, NULL, NULL, NULL, 'NORMAL', 1000, 'ENABLED', 'MEMBER'),
  (3, '13800138001', 'zSyoKVyHP6b6vFnUrMz6F1X12yJzaVzX9eOhddbKXHa8iJys0DHtSEMEDuSOADec', '张桂芳', '女', '1948-03-12', 158.0, '13900139001', 'NORMAL', 860, 'ENABLED', 'MEMBER'),
  (4, '13800138002', 'zSyoKVyHP6b6vFnUrMz6F1X12yJzaVzX9eOhddbKXHa8iJys0DHtSEMEDuSOADec', '李建国', '男', '1955-07-25', 170.0, '13900139002', 'SILVER', 1250, 'ENABLED', 'MEMBER'),
  (5, '13800138003', 'zSyoKVyHP6b6vFnUrMz6F1X12yJzaVzX9eOhddbKXHa8iJys0DHtSEMEDuSOADec', '王秀英', '女', '1950-11-02', 162.0, '13900139003', 'GOLD', 2100, 'ENABLED', 'MEMBER');

-- -------------------------------------------------------------
-- 健康评测问卷与题目
-- -------------------------------------------------------------
INSERT IGNORE INTO questionnaire
  (id, title, description, status)
VALUES
  (1, '基础健康状况调查问卷', '通过简单的问题了解您的基本健康状况', 'PUBLISHED');

INSERT IGNORE INTO question
  (id, questionnaire_id, content, type, options, sort_order)
VALUES
  (1, 1, '您的年龄是？', 'SINGLE', '["18-30岁", "31-45岁", "46-60岁", "60岁以上"]', 1),
  (2, 1, '您的睡眠质量如何？', 'SINGLE', '["很好，每天睡 7-8 小时", "一般，偶尔失眠", "较差，经常失眠", "非常差，严重影响生活"]', 2),
  (3, 1, '您每周运动几次？', 'SINGLE', '["几乎不运动", "1-2 次", "3-4 次", "5 次以上"]', 3),
  (4, 1, '请简要描述您目前的健康状况', 'TEXT', NULL, 4);

-- -------------------------------------------------------------
-- 健康记录
-- -------------------------------------------------------------
INSERT IGNORE INTO health_record
  (id, user_id, systolic, diastolic, blood_sugar, heart_rate, weight, bmi, memo, recorded_at)
VALUES
  (1, 3, 145, 92, 6.8, 78, 62.5, 25.0, '早上起床后测量', '2026-08-10 08:30:00'),
  (2, 4, 128, 82, 5.4, 72, 65.0, 22.5, NULL, '2026-08-11 09:00:00'),
  (3, 5, 118, 75, 5.1, 68, 58.0, 22.1, '体检后记录', '2026-08-12 07:45:00'),
  (4, 3, 142, 90, 6.5, 80, 62.8, 25.2, NULL, '2026-08-15 08:20:00');

-- -------------------------------------------------------------
-- 评测结果
-- -------------------------------------------------------------
INSERT IGNORE INTO assessment_result
  (id, user_id, questionnaire_id, answers, ai_score, ai_suggestion, status, completed_time, create_time)
VALUES
  (1, 3, 1, '{"version":1,"items":[{"qid":1,"type":"SINGLE","value":3},{"qid":2,"type":"SINGLE","value":1},{"qid":3,"type":"SINGLE","value":1},{"qid":4,"type":"TEXT","value":"血压偏高，睡眠尚可"}]}', 82, '整体健康状态良好，血压和血糖略高，建议控制饮食并定期复查。', 'SUCCESS', '2026-08-05 10:00:00', '2026-08-05 10:00:00'),
  (2, 4, 1, '{"version":1,"items":[{"qid":1,"type":"SINGLE","value":2},{"qid":2,"type":"SINGLE","value":0},{"qid":3,"type":"SINGLE","value":2},{"qid":4,"type":"TEXT","value":"平时有散步习惯，睡眠较好"}]}', 90, '各项指标良好，保持现有作息和运动习惯。', 'SUCCESS', '2026-08-06 15:30:00', '2026-08-06 15:30:00');

-- -------------------------------------------------------------
-- 体检套餐
-- -------------------------------------------------------------
INSERT IGNORE INTO appointment_package
  (id, name, description, price, suitable_people, items, status)
VALUES
  (1, '基础体检套餐', '适合健康人群的基础体检，包含常规检查项目', 500, '所有人群',
   '["血常规", "尿常规", "肝功能", "肾功能", "心电图", "胸部 X 光"]', 'ENABLED'),
  (2, '中老年体检套餐', '针对中老年人的全面体检，包含心脑血管等专项检查', 1000, '45 岁以上人群',
   '["基础套餐全部项目", "肿瘤标志物", "颈动脉彩超", "骨密度检测", "甲状腺功能"]', 'ENABLED'),
  (3, '女性专属套餐', '针对女性健康特点设计的专项体检套餐', 800, '女性人群',
   '["基础套餐全部项目", "妇科检查", "乳腺彩超", "HPV 检测", "TCT 检查"]', 'ENABLED');

-- -------------------------------------------------------------
-- 体检预约时段
-- -------------------------------------------------------------
INSERT IGNORE INTO appointment_slot
  (id, package_id, appoint_date, time_range, max_count, current_count, status)
VALUES
  (1, 1, '2026-08-20', '09:00-10:00', 10, 2, 'AVAILABLE'),
  (2, 1, '2026-08-20', '10:00-11:00', 10, 3, 'AVAILABLE'),
  (3, 2, '2026-08-21', '09:00-10:00', 8, 5, 'AVAILABLE'),
  (4, 2, '2026-08-21', '14:00-15:00', 8, 8, 'FULL'),
  (5, 3, '2026-08-22', '09:00-10:00', 6, 1, 'AVAILABLE'),
  (6, 3, '2026-08-22', '15:00-16:00', 6, 0, 'AVAILABLE');

-- -------------------------------------------------------------
-- 体检预约
-- -------------------------------------------------------------
INSERT IGNORE INTO appointment
  (id, user_id, slot_id, package_id, status, report_url, create_time)
VALUES
  (1, 3, 1, 1, 'CONFIRMED', NULL, '2026-08-14 09:00:00'),
  (2, 4, 3, 2, 'PENDING', NULL, '2026-08-15 10:30:00'),
  (3, 5, 2, 1, 'COMPLETED', 'data/upload/report/202608/demo_report_20260812.pdf', '2026-08-01 14:00:00'),
  (4, 3, 4, 2, 'CANCELED', NULL, '2026-08-16 11:20:00');

-- -------------------------------------------------------------
-- 社区活动
-- -------------------------------------------------------------
INSERT IGNORE INTO community_activity
  (id, title, content, registration_start, registration_end, activity_start, activity_end, max_participants, current_participants, status)
VALUES
  (1, '晨间八段锦活动', '由社区志愿者带领，适合晨起锻炼的老年人。', '2026-08-10 00:00:00', '2026-08-19 18:00:00', '2026-08-20 07:30:00', '2026-08-20 08:30:00', 30, 12, 'REGISTRATING'),
  (2, '手工编织兴趣班', '学习基础编织技巧，完成的作品可以带回。', '2026-08-12 00:00:00', '2026-08-25 18:00:00', '2026-08-26 14:00:00', '2026-08-26 16:00:00', 20, 6, 'REGISTRATING'),
  (3, '重阳节社区联欢会', '社区重阳节文艺演出与茶话会。', '2026-09-20 00:00:00', '2026-10-08 18:00:00', '2026-10-09 09:30:00', '2026-10-09 12:00:00', 100, 0, 'DRAFT');

-- -------------------------------------------------------------
-- 活动报名
-- -------------------------------------------------------------
INSERT IGNORE INTO activity_registration
  (id, user_id, activity_id, check_in_status)
VALUES
  (1, 3, 1, 'CHECKED_IN'),
  (2, 4, 1, 'NOT_CHECKED_IN'),
  (3, 5, 2, 'NOT_CHECKED_IN'),
  (4, 3, 2, 'NOT_CHECKED_IN');

-- -------------------------------------------------------------
-- 健康指导
-- -------------------------------------------------------------
INSERT IGNORE INTO health_guidance
  (id, user_id, type, content, status, is_read, create_time)
VALUES
  (1, 3, 'DIET', '建议清淡饮食，减少盐分摄入，每日固定时间监测血压并遵医嘱服药。', 'SUCCESS', 0, '2026-08-10 08:35:00'),
  (2, 3, 'EXERCISE', '建议每周进行 3-5 次快走或太极拳等有氧运动，每次 30 分钟左右。', 'SUCCESS', 1, '2026-08-10 08:36:00');

-- -------------------------------------------------------------
-- AI 对话会话与消息
-- -------------------------------------------------------------
INSERT IGNORE INTO ai_conversation_session
  (id, user_id, session_name, create_time)
VALUES
  (1, 3, '血压偏高怎么办', '2026-08-14 19:58:00'),
  (2, 4, '睡眠咨询', '2026-08-15 21:08:00');

INSERT IGNORE INTO ai_conversation_message
  (id, session_id, user_id, role, message, create_time)
VALUES
  (1, 1, 3, 'user', '我最近血压有点高，平时需要注意什么？', '2026-08-14 20:00:00'),
  (2, 1, 3, 'assistant', '建议您先每日固定时间测量血压并记录，饮食上减少盐分，保持规律作息，如有不适及时就医。', '2026-08-14 20:00:05'),
  (3, 2, 4, 'user', '晚上总是睡不好，有什么改善建议吗？', '2026-08-15 21:10:00'),
  (4, 2, 4, 'assistant', '睡前 1 小时减少使用手机，保持卧室安静和光线昏暗，白天适度运动，必要时可咨询医生。', '2026-08-15 21:10:06');

-- -------------------------------------------------------------
-- 站内消息
-- -------------------------------------------------------------
INSERT IGNORE INTO message
  (id, user_id, title, content, type, is_read, create_time)
VALUES
  (1, 3, '体检预约成功', '您已成功预约 2026-08-20 09:00-10:00 的基础体检套餐。', 'APPOINTMENT', 0, '2026-08-14 09:01:00'),
  (2, 3, '健康提醒', '您最近的血压测量结果偏高，请注意饮食和作息。', 'HEALTH_REMINDER', 1, '2026-08-10 08:40:00'),
  (3, 4, '活动报名成功', '您已成功报名晨间八段锦活动。', 'ACTIVITY', 1, '2026-08-12 10:00:00'),
  (4, 5, '系统通知', '欢迎使用 AI 智能养老社区管理系统。', 'SYSTEM', 0, '2026-08-01 09:00:00');

-- refresh_token 不预置示例数据，登录成功后由系统自动写入。
