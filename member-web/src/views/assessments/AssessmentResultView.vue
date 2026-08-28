<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/assessments'
import { formatDateTime, statusLabel } from '@/utils/format'
const route=useRoute(),loading=ref(true),error=ref(''),item=ref({}),timer=ref(null)
const isWaiting=()=>['PENDING','PROCESSING'].includes(item.value.status)
async function load(){try{item.value=await api.getAssessment(route.params.id);error.value='';clearTimeout(timer.value);if(isWaiting())timer.value=setTimeout(load,3000)}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load);onBeforeUnmount(()=>clearTimeout(timer.value))
</script>
<template><div><PageNav title="评测结果" /><main class="sub-page"><LoadState :loading="loading" :error="error" @retry="load"><section v-if="isWaiting()" class="card card-body" style="text-align:center;padding:38px 18px"><van-loading size="42" color="#176b68" vertical>AI 正在分析您的答案，请稍候…</van-loading><p style="color:var(--muted);line-height:1.7">答案已经安全保存，即使关闭页面也不会丢失。</p></section><template v-else-if="item.status==='SUCCESS'"><section class="hero" style="text-align:center"><span>本次健康评分</span><strong style="font-size:3rem">{{ item.aiScore }}<small style="font-size:1rem"> / 100</small></strong><p>完成时间 {{ formatDateTime(item.completedTime) }}</p></section><section class="card card-body" style="margin-top:14px"><h2 style="margin-top:0">个性化健康建议</h2><div class="article-content">{{ item.aiSuggestion }}</div></section><van-notice-bar style="margin-top:14px" wrapable :scrollable="false" text="AI 建议仅用于日常健康管理参考，如有不适请及时咨询医生。" /></template><section v-else class="card card-body"><van-empty image="error" :description="item.lastError||`${statusLabel(item.status)}，答案已保存`"><van-button type="primary" @click="load">刷新处理状态</van-button></van-empty></section></LoadState></main></div></template>
