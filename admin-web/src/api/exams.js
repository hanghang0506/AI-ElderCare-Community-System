import http, { unwrap } from '@/utils/request'

export const getPackages = (params) => unwrap(http.get('/api/admin/appointment-packages', { params }))
export const getPackage = (id) => unwrap(http.get(`/api/admin/appointment-packages/${id}`))
export const createPackage = (data) => unwrap(http.post('/api/admin/appointment-packages', data))
export const updatePackage = (id, data) => unwrap(http.put(`/api/admin/appointment-packages/${id}`, data))
export const updatePackageStatus = (id, status) => unwrap(http.patch(`/api/admin/appointment-packages/${id}/status`, { status }))
export const deletePackage = (id) => unwrap(http.delete(`/api/admin/appointment-packages/${id}`))
export const getSlots = (packageId, date) => unwrap(http.get(`/api/admin/appointment-packages/${packageId}/slots`, { params: { date } }))
export const generateSlots = (packageId, data) => unwrap(http.post(`/api/admin/appointment-packages/${packageId}/slots/batch`, data))
export const updateSlotStatus = (packageId, slotId, status) => unwrap(http.patch(`/api/admin/appointment-packages/${packageId}/slots/${slotId}/status`, { status }))
export const getAppointments = (params, archived = false) => unwrap(http.get(`/api/admin/appointments${archived ? '/archived' : ''}`, { params }))
export const getAppointment = (id) => unwrap(http.get(`/api/admin/appointments/${id}`))
export const updateAppointmentStatus = (id, status) => unwrap(http.patch(`/api/admin/appointments/${id}/status`, { status }))
export const uploadReport = (id, file, onUploadProgress) => {
  const form = new FormData(); form.append('file', file)
  return unwrap(http.post(`/api/admin/reports/${id}/file`, form, { headers: { 'Content-Type': 'multipart/form-data' }, onUploadProgress }))
}
