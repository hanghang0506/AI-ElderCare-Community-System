import dayjs from 'dayjs'
export const formatDate = (value, fallback = '—') => value ? dayjs(value).format('YYYY-MM-DD') : fallback
export const formatDateTime = (value, fallback = '—') => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : fallback
export const requestId = (prefix) => `${prefix}-${crypto.randomUUID()}`
export const genderLabel = (value) => ({ M: '男', MALE: '男', F: '女', FEMALE: '女', OTHER: '其他' }[value] || '未填写')
export const levelLabel = (value) => ({ NORMAL: '普通会员', SILVER: '银卡会员', GOLD: '金卡会员', PLATINUM: '铂金会员', DIAMOND: '钻石会员' }[value] || value || '普通会员')
export const levelClass = (value) => `member-level member-level--${String(value || 'NORMAL').toLowerCase()}`
export const messageTypeLabel = (value) => ({ APPOINTMENT:'体检预约', ACTIVITY:'社区活动', SYSTEM:'系统通知', HEALTH_REMINDER:'健康提醒' }[value] || value || '站内消息')
export const messageTypeType = (value) => ({ APPOINTMENT:'primary', ACTIVITY:'success', SYSTEM:'default', HEALTH_REMINDER:'warning' }[value] || 'default')
export const plainMessageContent = (value) => String(value || '').replace(/^\s{0,3}#{1,6}\s*/gm, '').replace(/^\s*[-*+]\s+/gm, '').replace(/\*\*|__|`/g, '').trim()
export const trendDirectionLabel = (value) => ({ UP:'上升', DOWN:'下降', STABLE:'平稳', INSUFFICIENT_DATA:'暂无趋势' }[value] || '暂无趋势')
export const healthIndicatorLabel = (value) => ({ SYSTOLIC:'收缩压', DIASTOLIC:'舒张压', BLOOD_SUGAR:'血糖', HEART_RATE:'心率', WEIGHT:'体重', BMI:'BMI' }[value] || value || '健康指标')
export const guidanceStatusLabel = (value) => ({ PENDING:'正在生成建议', PROCESSING:'正在生成建议', SUCCESS:'建议已生成', FAILED:'生成失败，等待重试' }[value] || value || '处理中')
export const statusLabel = (value) => ({ ENABLED:'可用', DISABLED:'已停用', DRAFT:'草稿', REGISTRATING:'报名中', REGISTERED:'已报名', IN_PROGRESS:'进行中', ENDED:'已结束', PENDING:'等待分析', CONFIRMED:'已确认', COMPLETED:'已完成', CANCELLED:'已取消', SUCCESS:'已完成', PROCESSING:'分析中', FAILED:'待重试', CHECKED_IN:'已签到', NOT_CHECKED_IN:'未签到' }[value] || value || '—')
export const statusType = (value) => ({ ENABLED:'success', REGISTRATING:'success', REGISTERED:'primary', CONFIRMED:'primary', COMPLETED:'success', SUCCESS:'success', CHECKED_IN:'success', PENDING:'warning', PROCESSING:'warning', GENERATING:'warning', INTERRUPTED:'warning', FAILED:'danger', CANCELLED:'default', DISABLED:'default' }[value] || 'default')
export const pageList = (page) => page?.list || []
