import http, { unwrap } from '@/utils/request'
export const getQuestionnaires = () => unwrap(http.get('/api/member/questionnaires'))
export const getQuestionnaire = (id) => unwrap(http.get(`/api/member/questionnaires/${id}`))
export const submitAssessment = (data) => unwrap(http.post('/api/member/assessments', data))
export const getAssessmentHistory = () => unwrap(http.get('/api/member/assessments'))
export const getAssessment = (id) => unwrap(http.get(`/api/member/assessments/${id}`))
