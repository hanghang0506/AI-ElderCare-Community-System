import http, { apiUrl, refreshAccessToken, unwrap } from '@/utils/request'
import { readAuth } from '@/utils/token-storage'

export const getSessions = () => unwrap(http.get('/api/member/ai/sessions'))
export const getSession = (id) => unwrap(http.get(`/api/member/ai/sessions/${id}`))
export const createSession = (data) => unwrap(http.post('/api/member/ai/sessions', data))
export const deleteSession = (id) => unwrap(http.delete(`/api/member/ai/sessions/${id}`))
export const getMessages = (id) => unwrap(http.get(`/api/member/ai/sessions/${id}/messages`))

async function openStream(sessionId, message, token, signal) {
  return fetch(apiUrl(`/api/member/ai/sessions/${sessionId}/messages/stream`), {
    method: 'POST',
    signal,
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
    },
    body: JSON.stringify({ message }),
  })
}

async function responseError(response) {
  try {
    const body = await response.json()
    return new Error(body?.msg || `AI 请求失败（${response.status}）`)
  } catch {
    return new Error(`AI 请求失败（${response.status}）`)
  }
}

/**
 * 后端是带 JSON 请求体的 POST SSE，浏览器 EventSource 不能满足该条件，
 * 因此用 fetch 逐段读取 data: 行；不额外引入流式请求库。
 */
export async function streamMessage(sessionId, message, { signal, onChunk }) {
  let token = readAuth().accessToken
  let response = await openStream(sessionId, message, token, signal)
  if (response.status === 401) {
    token = await refreshAccessToken()
    response = await openStream(sessionId, message, token, signal)
  }
  if (!response.ok) throw await responseError(response)
  // 全局业务异常仍可能以 HTTP 200 + JsonResult 返回，不能把它误当成空 SSE。
  if ((response.headers.get('content-type') || '').includes('application/json')) {
    const body = await response.json()
    throw new Error(body?.msg || 'AI 请求失败')
  }
  if (!response.body) throw new Error('当前浏览器不支持流式响应')

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  const emitBlock = (block) => {
    const lines = block.split('\n')
    const dataLines = lines
      .filter((line) => line.startsWith('data:'))
      .map((line) => line.slice(5).replace(/^ /, ''))
    // Spring 正常返回 data: 行；保留纯文本兜底，便于兼容不同 WebFlux 编码器。
    const data = dataLines.length ? dataLines.join('\n') : lines
      .filter((line) => !/^(event:|id:|retry:|:)/.test(line))
      .join('\n')
    if (data && data !== '[DONE]') onChunk(data)
  }

  while (true) {
    const { value, done } = await reader.read()
    buffer += decoder.decode(value, { stream: !done }).replace(/\r\n/g, '\n')
    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      emitBlock(buffer.slice(0, boundary))
      buffer = buffer.slice(boundary + 2)
      boundary = buffer.indexOf('\n\n')
    }
    if (done) break
  }
  if (buffer.trim()) emitBlock(buffer)
}
