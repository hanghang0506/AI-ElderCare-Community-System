import dayjs from 'dayjs'

export const formatDateTime = (value) => value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-'
export const formatDate = (value) => value ? dayjs(value).format('YYYY-MM-DD') : '-'
export const requestId = (prefix) => `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`

const statusMap = {
  ENABLED: ['启用', 'success'], DISABLED: ['禁用', 'danger'],
  PUBLISHED: ['已发布', 'success'], DRAFT: ['草稿', 'info'], OFFLINE: ['已下架', 'info'],
  REGISTRATING: ['报名中', 'success'], IN_PROGRESS: ['进行中', 'warning'], ENDED: ['已结束', 'info'], CANCELLED: ['已取消', 'danger'], CANCELED: ['已取消', 'danger'],
  PENDING: ['待处理', 'warning'], CONFIRMED: ['已确认', 'primary'], COMPLETED: ['已完成', 'success'],
  SUCCESS: ['成功', 'success'], FAILED: ['失败', 'danger'], PROCESSING: ['处理中', 'warning'],
  CHECKED_IN: ['已签到', 'success'], NOT_CHECKED_IN: ['未签到', 'info'], OPEN: ['开放', 'success'], CLOSED: ['关闭', 'info'],
}
export const statusMeta = (status) => statusMap[status] || [status || '未知', 'info']
export const levelLabel = (level) => ({ NORMAL: '普通', SILVER: '白银', GOLD: '黄金', PLATINUM: '铂金', DIAMOND: '钻石' }[level] || level)
