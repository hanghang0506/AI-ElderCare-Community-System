import http, { unwrap } from '@/utils/request'
export const getActivities = (params) => unwrap(http.get('/api/member/activities', { params }))
export const getMyActivities = (params) => unwrap(http.get('/api/member/activities/mine', { params }))
export const getActivity = (id) => unwrap(http.get(`/api/member/activities/${id}`))
export const getRegistration = (id) => unwrap(http.get(`/api/member/activities/${id}/registration`))
export const registerActivity = (id) => unwrap(http.post(`/api/member/activities/${id}/register`))
export const cancelActivity = (id) => unwrap(http.post(`/api/member/activities/${id}/cancel`))
export const checkIn = (id) => unwrap(http.post(`/api/member/activities/${id}/check-in`))
