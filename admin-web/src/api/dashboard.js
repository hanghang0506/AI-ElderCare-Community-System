import http, { unwrap } from '@/utils/request'
export const getDashboardSummary = () => unwrap(http.get('/api/admin/dashboard/summary'))
