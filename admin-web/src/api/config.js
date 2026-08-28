import http, { unwrap } from '@/utils/request'
export const getConfigs = () => unwrap(http.get('/api/admin/config'))
export const getConfig = (key) => unwrap(http.get(`/api/admin/config/${encodeURIComponent(key)}`))
export const updateConfig = (data) => unwrap(http.post('/api/admin/config/update', data))
