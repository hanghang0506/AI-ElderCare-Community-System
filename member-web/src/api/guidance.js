import http, { unwrap } from '@/utils/request'

export const getGuidanceList = () => unwrap(http.get('/api/member/health-guidance'))
export const getGuidance = (id) => unwrap(http.get(`/api/member/health-guidance/${id}`))
export const readGuidance = (id) => unwrap(http.patch(`/api/member/health-guidance/${id}/read`))
