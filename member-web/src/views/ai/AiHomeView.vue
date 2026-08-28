<script setup>
import { onMounted, ref } from 'vue'
import { showSuccessToast } from 'vant'
import LoadState from '@/components/LoadState.vue'
import * as aiApi from '@/api/ai'
import * as guidanceApi from '@/api/guidance'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime, guidanceStatusLabel, healthIndicatorLabel, plainMessageContent, statusType } from '@/utils/format'

const loading = ref(true), error = ref(''), sessions = ref([]), guidance = ref([])
const creating = ref(false), sessionName = ref(''), submitting = ref(false)

async function load() {
  loading.value = true; error.value = ''
  const [sessionResult, guidanceResult] = await Promise.allSettled([
    aiApi.getSessions(), guidanceApi.getGuidanceList(),
  ])
  if (sessionResult.status === 'fulfilled') sessions.value = sessionResult.value || []
  if (guidanceResult.status === 'fulfilled') guidance.value = guidanceResult.value || []
  if (sessionResult.status === 'rejected' && guidanceResult.status === 'rejected') {
    error.value = sessionResult.reason?.message || 'AI 服务加载失败'
  }
  loading.value = false
}

async function createConversation() {
  const name = sessionName.value.trim()
  if (!name) return
  submitting.value = true
  try {
    const created = await aiApi.createSession({ sessionName: name })
    sessions.value.unshift(created)
    sessionName.value = ''; creating.value = false
    showSuccessToast('会话已创建')
  } finally { submitting.value = false }
}

async function removeConversation(item) {
  const confirmed = await confirmAction({
    title: '删除这段对话？',
    message: '会话和其中的历史消息都会从列表中移除。',
  })
  if (!confirmed) return
  await aiApi.deleteSession(item.id)
  sessions.value = sessions.value.filter((session) => session.id !== item.id)
  showSuccessToast('会话已删除')
}

onMounted(load)
</script>

<template>
  <div class="page top-safe ai-home">
    <section class="ai-hero">
      <div class="ai-mark"><van-icon name="chat-o" /></div>
      <div><span>您的专属健康伙伴</span><h1>AI 健康助手</h1><p>可以继续上次咨询，也可以开始一个新话题</p></div>
    </section>

    <LoadState :loading="loading" :error="error" @retry="load">
      <section v-if="creating" class="card create-card">
        <van-field v-model="sessionName" maxlength="100" show-word-limit autofocus
          label="会话名称" placeholder="例如：血压健康咨询" @keyup.enter="createConversation" />
        <div class="create-actions">
          <van-button @click="creating=false;sessionName=''">取消</van-button>
          <van-button type="primary" :loading="submitting" :disabled="!sessionName.trim()" @click="createConversation">创建并开始</van-button>
        </div>
      </section>
      <van-button v-else class="new-chat" type="primary" icon="plus" @click="creating=true">开始新的健康咨询</van-button>

      <div class="section-head"><h2>我的对话</h2><span>{{ sessions.length }} 个会话</span></div>
      <section v-if="!sessions.length" class="card">
        <van-empty description="还没有对话，向 AI 问一个健康问题吧" />
      </section>
      <article v-for="item in sessions" :key="item.id" class="conversation-card">
        <router-link :to="`/ai/sessions/${item.id}`" class="conversation-main">
          <div class="conversation-icon"><van-icon name="comment-o" /></div>
          <div><h3>{{ item.sessionName }}</h3><p>最近更新 {{ formatDateTime(item.updateTime) }}</p></div>
          <van-icon name="arrow" color="#60717c" />
        </router-link>
        <button class="delete-chat" type="button" aria-label="删除会话" @click="removeConversation(item)"><van-icon name="delete-o" /></button>
      </article>

      <div class="section-head"><h2>健康建议</h2><router-link to="/health-guidance">查看全部</router-link></div>
      <section v-if="!guidance.length" class="card card-body guidance-empty">
        <van-icon name="shield-o" /><div><strong>暂无异常健康提醒</strong><p>录入健康数据后，系统会在指标异常时生成建议。</p></div>
      </section>
      <router-link v-for="item in guidance.slice(0, 2)" :key="item.id" :to="`/health-guidance/${item.id}`" class="guidance-card">
        <div class="guidance-title"><span v-if="!item.isRead" class="unread-dot" /><strong>{{ healthIndicatorLabel(item.indicator) }}健康建议</strong><van-tag :type="statusType(item.status)">{{ guidanceStatusLabel(item.status) }}</van-tag></div>
        <p>{{ plainMessageContent(item.content) || '建议正在生成，请稍后查看。' }}</p>
        <small>{{ item.abnormalDate }}</small>
      </router-link>
    </LoadState>
    <van-notice-bar class="ai-notice" wrapable :scrollable="false" text="AI 建议仅供日常健康管理参考，身体不适时请及时就医。" />
  </div>
</template>

<style scoped>
.ai-home{background:linear-gradient(180deg,#edf6f4 0,var(--canvas) 330px)}
.ai-hero{display:flex;gap:15px;align-items:center;padding:20px;margin-bottom:16px;border-radius:25px;color:#fff;background:linear-gradient(135deg,#173b57,#176b68 72%,#35a28f);box-shadow:var(--shadow)}
.ai-mark{display:grid;flex:0 0 58px;width:58px;height:58px;place-items:center;border-radius:19px;background:rgba(255,255,255,.15);font-size:32px}.ai-hero span{font-size:.76rem;opacity:.76}.ai-hero h1{margin:3px 0;font-size:1.45rem}.ai-hero p{margin:0;color:rgba(255,255,255,.76);font-size:.78rem;line-height:1.5}
.create-card{padding-bottom:14px}.create-actions{display:flex;justify-content:flex-end;gap:9px;padding:10px 14px 0}.create-actions .van-button{min-height:44px}.new-chat{width:100%;box-shadow:0 7px 18px rgba(23,107,104,.2)}
.conversation-card{display:flex;align-items:center;overflow:hidden;margin-bottom:11px;border:1px solid var(--line);border-radius:18px;background:#fff}.conversation-main{display:grid;flex:1;grid-template-columns:44px minmax(0,1fr) 20px;gap:11px;align-items:center;min-width:0;padding:15px}.conversation-icon{display:grid;width:44px;height:44px;place-items:center;border-radius:14px;color:var(--brand);background:var(--brand-soft);font-size:23px}.conversation-main h3{overflow:hidden;margin:0 0 4px;font-size:.98rem;text-overflow:ellipsis;white-space:nowrap}.conversation-main p{margin:0;color:var(--muted);font-size:.75rem}.delete-chat{align-self:stretch;width:52px;border:0;border-left:1px solid var(--line);color:#a34b4b;background:#fff;font-size:21px}
.guidance-empty{display:flex;align-items:center;gap:14px}.guidance-empty>.van-icon{color:var(--brand);font-size:34px}.guidance-empty p{margin:5px 0 0;color:var(--muted);font-size:.82rem;line-height:1.5}.guidance-card{display:block;padding:16px;margin-bottom:11px;border:1px solid #d7e7e3;border-radius:18px;background:linear-gradient(135deg,#fff,#f1f8f6)}.guidance-title{display:flex;align-items:center;gap:8px}.guidance-title strong{flex:1}.unread-dot{width:9px;height:9px;border-radius:50%;background:var(--accent)}.guidance-card p{display:-webkit-box;overflow:hidden;margin:10px 0 7px;color:#3d535e;font-size:.86rem;line-height:1.65;-webkit-line-clamp:2;-webkit-box-orient:vertical}.guidance-card small{color:var(--muted)}.ai-notice{margin-top:18px;border-radius:14px}
</style>
