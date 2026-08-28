import http, { unwrap } from '@/utils/request'
export const getMessages = (params) => unwrap(http.get('/api/member/messages', { params }))
export const getMessage = (id) => unwrap(http.get(`/api/member/messages/${id}`))
export const readMessage = (id) => unwrap(http.patch(`/api/member/messages/${id}/read`))
export const readAll = () => unwrap(http.patch('/api/member/messages/read-all'))
export const unreadCount = () => unwrap(http.get('/api/member/messages/unread-count'))
