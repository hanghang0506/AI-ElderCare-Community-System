<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/assessments'
import { formatDateTime, statusLabel, statusType } from '@/utils/format'
const loading=ref(true),error=ref(''),rows=ref([]),titles=ref({})
async function load(){loading.value=true;try{const [history,questionnaires]=await Promise.all([api.getAssessmentHistory(),api.getQuestionnaires()]);rows.value=history||[];titles.value=Object.fromEntries((questionnaires||[]).map(x=>[x.id,x.title]))}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="评测历史" /><main class="sub-page"><LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="还没有完成评测" @retry="load"><router-link v-for="item in rows" :key="item.id" :to="`/assessment-results/${item.id}`" class="list-card" style="display:block"><div style="display:flex;justify-content:space-between;gap:10px"><div><h3 class="list-title">{{ titles[item.questionnaireId]||`健康评测 #${item.questionnaireId}` }}</h3><span style="color:var(--muted);font-size:.8rem">{{ formatDateTime(item.createTime) }}</span></div><div style="text-align:right"><strong v-if="item.aiScore!=null" style="display:block;color:var(--brand);font-size:1.35rem">{{ item.aiScore }} 分</strong><van-tag :type="statusType(item.status)">{{ statusLabel(item.status) }}</van-tag></div></div></router-link></LoadState></main></div></template>
