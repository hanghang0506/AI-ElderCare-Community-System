<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/ai'
import { formatDateTime, plainMessageContent } from '@/utils/format'

const route = useRoute()
const loading = ref(true), error = ref(''), session = ref({}), messages = ref([])
const input = ref(''), sending = ref(false), streamState = ref(''), messageArea = ref(null)
let streamController = null, timeoutId = null, typingTimer = null, pendingText = '', typingWaiters = []

function scrollToBottom() {
  nextTick(() => { if (messageArea.value) messageArea.value.scrollTop = messageArea.value.scrollHeight })
}

async function load() {
  loading.value = true; error.value = ''
  try {
    const [sessionValue, messageValues] = await Promise.all([
      api.getSession(route.params.id), api.getMessages(route.params.id),
    ])
    session.value = sessionValue || {}; messages.value = messageValues || []
    scrollToBottom()
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
}

function startTyping(target) {
  if (typingTimer) return
  typingTimer = window.setInterval(() => {
    if (!pendingText) {
      clearInterval(typingTimer); typingTimer = null
      typingWaiters.splice(0).forEach((resolve) => resolve())
      return
    }
    // 固定每次只显示少量字符：即使上游一次返回整段，也能看见稳定的打字机效果。
    const count = Math.min(2, pendingText.length)
    target.message += pendingText.slice(0, count)
    pendingText = pendingText.slice(count)
    scrollToBottom()
  }, 24)
}

function waitForTyping() {
  if (!pendingText && !typingTimer) return Promise.resolve()
  return new Promise((resolve) => typingWaiters.push(resolve))
}

async function send() {
  const text = input.value.trim()
  if (!text || sending.value) return
  pendingText = ''
  input.value = ''; sending.value = true; streamState.value = '正在连接 AI…'
  const now = new Date().toISOString()
  messages.value.push({ id: `user-${Date.now()}`, role: 'user', message: text, status: 'SUCCESS', createTime: now })
  // 必须让正在追加文字的对象本身成为响应式对象。
  // 如果只把普通对象 push 进响应式数组，继续修改原对象不会触发 Vue 逐字重绘。
  const assistant = reactive({
    id: `assistant-${Date.now()}`,
    role: 'assistant',
    message: '',
    status: 'GENERATING',
    createTime: now,
  })
  messages.value.push(assistant); scrollToBottom()

  streamController = new AbortController()
  let timedOut = false, serviceFailed = false
  timeoutId = window.setTimeout(() => { timedOut = true; streamController?.abort() }, 65000)
  try {
    await api.streamMessage(route.params.id, text, {
      signal: streamController.signal,
      onChunk(chunk) {
        streamState.value = 'AI 正在回复…'
        if (chunk.includes('AI 服务暂时不可用')) serviceFailed = true
        pendingText += chunk
        startTyping(assistant)
      },
    })
    // 网络流已经结束，后面的等待只用于把队列中的文字逐步显示完。
    clearTimeout(timeoutId); timeoutId = null
    await waitForTyping()
    assistant.status = serviceFailed ? 'FAILED' : 'SUCCESS'
    streamState.value = serviceFailed ? 'AI 服务暂时不可用，请稍后再试' : ''
  } catch (e) {
    await waitForTyping()
    assistant.status = timedOut ? 'FAILED' : 'INTERRUPTED'
    assistant.errorMessage = timedOut ? '等待超过 65 秒，请稍后重试' : (e.name === 'AbortError' ? '本次生成已中断' : e.message)
    streamState.value = assistant.errorMessage
  } finally {
    clearTimeout(timeoutId); timeoutId = null; streamController = null; sending.value = false
    scrollToBottom()
  }
}

function stopStream() {
  streamController?.abort()
}

onMounted(load)
onBeforeUnmount(() => {
  clearTimeout(timeoutId); clearInterval(typingTimer)
  streamController?.abort()
  typingWaiters.splice(0).forEach((resolve) => resolve())
})
</script>

<template>
  <div class="chat-page">
    <PageNav :title="session.sessionName || 'AI 健康咨询'" />
    <LoadState :loading="loading" :error="error" @retry="load">
      <main ref="messageArea" class="message-area">
        <section class="chat-tip"><van-icon name="shield-o" />请勿使用 AI 建议替代医生诊断或紧急救治。</section>
        <div v-if="!messages.length" class="welcome-message">
          <div class="assistant-avatar"><van-icon name="chat-o" /></div>
          <div><strong>您好，我是 AI 健康助手</strong><p>您可以描述最近的身体状况，或询问日常饮食、运动和健康管理问题。</p></div>
        </div>
        <article v-for="item in messages" :key="item.id" class="message-row" :class="{ mine: item.role === 'user' }">
          <div v-if="item.role !== 'user'" class="assistant-avatar"><van-icon name="chat-o" /></div>
          <div class="message-wrap">
            <div class="bubble" :class="{ failed: ['FAILED','INTERRUPTED'].includes(item.status) }">
              <span v-if="item.status === 'GENERATING' && !item.message" class="thinking"><i/><i/><i/></span>
              <span v-else>{{ plainMessageContent(item.message) || '本次没有生成有效内容' }}</span>
            </div>
            <small>{{ formatDateTime(item.createTime) }}<template v-if="item.errorMessage"> · {{ item.errorMessage }}</template></small>
          </div>
        </article>
      </main>
      <footer class="composer">
        <div v-if="streamState" class="stream-state">
          <span>{{ streamState }}</span><button v-if="sending" type="button" @click="stopStream">停止生成</button>
        </div>
        <div class="composer-row">
          <van-field v-model="input" type="textarea" rows="1" autosize maxlength="4000" placeholder="请输入您的健康问题…" :disabled="sending" @keyup.ctrl.enter="send" />
          <van-button class="send-button" type="primary" icon="guide-o" :loading="sending" :disabled="!input.trim()" @click="send" />
        </div>
      </footer>
    </LoadState>
  </div>
</template>

<style scoped>
.chat-page{height:100dvh;overflow:hidden;background:#eef2f1}.message-area{height:calc(100dvh - 64px);overflow-y:auto;padding:15px 14px calc(122px + env(safe-area-inset-bottom));scroll-behavior:smooth}.chat-tip{padding:10px 13px;margin:0 auto 18px;border-radius:12px;color:#6b5a35;background:#fff7dc;text-align:center;font-size:.76rem;line-height:1.5}.chat-tip .van-icon{margin-right:5px}.welcome-message{display:flex;gap:10px;align-items:flex-start;padding:17px;margin-bottom:18px;border:1px solid var(--line);border-radius:18px;background:#fff}.welcome-message strong{font-size:.94rem}.welcome-message p{margin:7px 0 0;color:var(--muted);font-size:.83rem;line-height:1.65}.message-row{display:flex;gap:9px;align-items:flex-start;margin-bottom:17px}.message-row.mine{justify-content:flex-end}.assistant-avatar{display:grid;flex:0 0 38px;width:38px;height:38px;place-items:center;border-radius:13px;color:#fff;background:linear-gradient(135deg,var(--brand-dark),var(--brand));box-shadow:0 4px 11px rgba(23,107,104,.16);font-size:20px}.message-wrap{max-width:78%}.bubble{padding:12px 14px;border:1px solid var(--line);border-radius:6px 17px 17px 17px;color:#29404c;background:#fff;line-height:1.75;white-space:pre-wrap;overflow-wrap:anywhere}.mine .bubble{color:#fff;border-color:var(--brand);border-radius:17px 6px 17px 17px;background:var(--brand)}.bubble.failed{border-color:#e4b3a9;background:#fff5f2;color:#8e3930}.message-wrap small{display:block;margin-top:4px;color:var(--muted);font-size:.67rem}.mine .message-wrap small{text-align:right}.thinking{display:flex;gap:5px;padding:5px 1px}.thinking i{width:7px;height:7px;border-radius:50%;background:#8aa5a4;animation:pulse 1.1s infinite}.thinking i:nth-child(2){animation-delay:.15s}.thinking i:nth-child(3){animation-delay:.3s}@keyframes pulse{0%,70%,100%{opacity:.3;transform:translateY(0)}35%{opacity:1;transform:translateY(-3px)}}
.composer{position:fixed;z-index:10;bottom:0;width:min(100%,520px);padding:9px 12px calc(9px + env(safe-area-inset-bottom));border-top:1px solid var(--line);background:rgba(255,255,255,.96);box-shadow:0 -6px 24px rgba(21,42,56,.08);backdrop-filter:blur(12px)}.composer-row{display:flex;align-items:flex-end;gap:8px}.composer .van-field{flex:1;min-height:50px;max-height:118px;overflow-y:auto;padding:11px 14px;border:1px solid var(--line);border-radius:16px;background:#f7f9f8}.send-button{flex:0 0 50px;width:50px;padding:0;border-radius:16px}.stream-state{display:flex;justify-content:space-between;gap:12px;padding:0 5px 7px;color:var(--muted);font-size:.75rem}.stream-state button{border:0;color:var(--danger);background:transparent;font-weight:700}
</style>
