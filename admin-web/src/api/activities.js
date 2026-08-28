import http, { unwrap } from '@/utils/request'
export const getActivities = (params) => unwrap(http.get('/api/admin/activities', { params }))
export const getActivity = (id) => unwrap(http.get(`/api/admin/activities/${id}`))
export const createActivity = (data) => unwrap(http.post('/api/admin/activities', data))
export const updateActivity = (id, data) => unwrap(http.put(`/api/admin/activities/${id}`, data))
export const updateActivityStatus = (id, status) => unwrap(http.patch(`/api/admin/activities/${id}/status`, { status }))
export const deleteActivity = (id) => unwrap(http.delete(`/api/admin/activities/${id}`))
export const getRegistrations = (id, params) => unwrap(http.get(`/api/admin/activities/${id}/registrations`, { params }))
