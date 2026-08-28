import http, { unwrap } from '@/utils/request'
export const sendSingleMessage = (data) => unwrap(http.post('/api/admin/messages/single', data))
export const sendBatchMessage = (data) => unwrap(http.post('/api/admin/messages/batch', data))
export const getNotificationTasks = (params) => unwrap(http.get('/api/admin/notifications/tasks', { params }))
export const getFailedNotifications = (params) => unwrap(http.get('/api/admin/notifications/failures', { params }))
export const retryNotification = (id) => unwrap(http.post(`/api/admin/notifications/${id}/retry`))
