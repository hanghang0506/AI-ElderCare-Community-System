import http, { unwrap } from '@/utils/request'
export const getProfile = () => unwrap(http.get('/api/member/profile'))
export const updateProfile = (data) => unwrap(http.put('/api/member/profile', data))
export const changePassword = (data) => unwrap(http.put('/api/member/profile/password', data))
export const uploadAvatar = (file, onProgress) => {
  const form = new FormData(); form.append('file', file)
  return unwrap(http.post('/api/member/files/avatar', form, { headers: { 'Content-Type': 'multipart/form-data' }, onUploadProgress: onProgress }))
}
export const getPointsBalance = () => unwrap(http.get('/api/member/points/balance'))
export const getPointsRecords = (params) => unwrap(http.get('/api/member/points/records', { params }))
