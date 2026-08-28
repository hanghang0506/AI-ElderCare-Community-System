import http, { unwrap } from '@/utils/request'
export const getPackages = (params) => unwrap(http.get('/api/member/appointments/packages', { params }))
export const getPackage = (id) => unwrap(http.get(`/api/member/appointments/packages/${id}`))
export const getSlots = (id, date) => unwrap(http.get(`/api/member/appointments/packages/${id}/slots`, { params: { date } }))
export const getAppointments = (params) => unwrap(http.get('/api/member/appointments', { params }))
export const getAppointment = (id) => unwrap(http.get(`/api/member/appointments/${id}`))
export const createAppointment = (data) => unwrap(http.post('/api/member/appointments', data))
export const cancelAppointment = (id, reason) => unwrap(http.post(`/api/member/appointments/${id}/cancel`, { reason }))
export const getReportUrl = (id) => unwrap(http.get(`/api/reports/${id}/download`))
