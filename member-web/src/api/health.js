import http, { unwrap } from '@/utils/request'
export const createRecord = (data) => unwrap(http.post('/api/member/health-records', data))
export const getRecords = (params) => unwrap(http.get('/api/member/health-records', { params }))
export const getRecord = (id) => unwrap(http.get(`/api/member/health-records/${id}`))
export const getTrend = (indicator) => unwrap(http.get('/api/member/health-records/trends', { params: { indicator } }))
export const getGuidance = () => unwrap(http.get('/api/member/health-guidance'))
export const getGuidanceDetail = (id) => unwrap(http.get(`/api/member/health-guidance/${id}`))
export const readGuidance = (id) => unwrap(http.patch(`/api/member/health-guidance/${id}/read`))
