<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/assessments'
const loading=ref(true),error=ref(''),rows=ref([])
async function load(){loading.value=true;try{rows.value=await api.getQuestionnaires()||[]}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="健康评测" right-text="评测历史" @right="$router.push('/assessments/history')" /><main class="sub-page"><section class="hero" style="margin-bottom:16px"><span>AI 个性化分析</span><strong>用几分钟，更了解自己</strong><p>完成评测可获得积分，建议仅供健康管理参考</p></section><LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="暂无已发布问卷" @retry="load"><router-link v-for="item in rows" :key="item.id" :to="`/assessments/${item.id}/answer`" class="list-card" style="display:block"><div style="display:flex;justify-content:space-between;gap:12px"><div><h2 class="list-title">{{ item.title }}</h2><p style="margin:6px 0;color:var(--muted);font-size:.88rem;line-height:1.6">{{ item.description||'完成问卷，获取个性化健康建议' }}</p></div><van-icon name="arrow" color="#60717c" /></div><div class="status-row"><span style="color:var(--brand);font-size:.85rem;font-weight:700">完成奖励积分</span><span style="color:var(--muted);font-size:.8rem">{{ item.questions?.length||'多' }} 道题</span></div></router-link></LoadState></main></div></template>
