<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/health'
import { formatDateTime } from '@/utils/format'
const route=useRoute(),loading=ref(true),error=ref(''),item=ref({})
async function load(){loading.value=true;try{item.value=await api.getRecord(route.params.id)}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="健康记录详情" /><main class="sub-page"><LoadState :loading="loading" :error="error" @retry="load"><section class="hero"><span>本次 BMI</span><strong>{{ item.bmi??'—' }}</strong><p>{{ formatDateTime(item.recordedAt) }} 测量</p></section><section class="card card-body" style="margin-top:14px"><dl class="detail-list"><div class="detail-row"><dt>收缩压</dt><dd>{{ item.systolic??'—' }} mmHg</dd></div><div class="detail-row"><dt>舒张压</dt><dd>{{ item.diastolic??'—' }} mmHg</dd></div><div class="detail-row"><dt>血糖</dt><dd>{{ item.bloodSugar??'—' }} mmol/L</dd></div><div class="detail-row"><dt>心率</dt><dd>{{ item.heartRate??'—' }} 次/分</dd></div><div class="detail-row"><dt>体重</dt><dd>{{ item.weight }} kg</dd></div><div class="detail-row"><dt>备注</dt><dd>{{ item.memo||'无' }}</dd></div></dl></section></LoadState></main></div></template>
