import http, { unwrap } from '@/utils/request'

export const getMembers = (params) => unwrap(http.get('/api/admin/members', { params }))
export const getMemberDetail = (id) => unwrap(http.get(`/api/admin/members/${id}`))
export const updateMemberStatus = (id, status) => unwrap(http.patch(`/api/admin/members/${id}/status`, { status }))
export const updateMemberLevel = (id, memberLevel) => unwrap(http.patch(`/api/admin/members/${id}/level`, { memberLevel }))
export const resetMemberPassword = (id, newPassword) => unwrap(http.post(`/api/admin/members/${id}/reset-password`, { newPassword }))
export const adjustMemberPoints = (id, data) => unwrap(http.post(`/api/admin/members/${id}/points/adjust`, data))
