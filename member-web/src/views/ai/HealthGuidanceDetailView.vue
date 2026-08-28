<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/guidance'
import { formatDateTime, guidanceStatusLabel, healthIndicatorLabel, plainMessageContent, statusType } from '@/utils/format'

const route = useRoute(), loading = ref(true), error = ref(''), item = ref({})
async function load() {
  loading.value = true; error.value = ''
  try {
    item.value = await api.getGuidance(route.params.id)
    if (!item.value.isRead) {
      await api.readGuidance(route.params.id)
      item.value.isRead = 1
    }
  } catch (e) { error.value = e.message }
  finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <div>
    <PageNav title="健康建议详情" />
    <main class="sub-page guidance-detail">
      <LoadState :loading="loading" :error="error" @retry="load">
        <section class="guidance-hero">
          <div class="hero-icon"><van-icon name="shield-o" /></div>
          <div><span>关注指标</span><h1>{{ healthIndicatorLabel(item.indicator) }}</h1><p>异常记录日期：{{ item.abnormalDate }}</p></div>
        </section>
        <section class="card card-body status-card">
          <div><span>建议状态</span><strong>{{ guidanceStatusLabel(item.status) }}</strong></div>
          <van-tag :type="statusType(item.status)" size="medium">{{ guidanceStatusLabel(item.status) }}</van-tag>
        </section>
        <section v-if="item.status === 'SUCCESS'" class="card card-body article-card">
          <h2>个性化健康建议</h2>
          <div class="article-content">{{ plainMessageContent(item.content) }}</div>
          <van-divider />
          <small>生成时间 {{ formatDateTime(item.createTime) }}</small>
        </section>
        <section v-else class="card card-body waiting-card">
          <van-loading v-if="['PENDING','PROCESSING'].includes(item.status)" color="#176b68" vertical>AI 正在生成建议，请稍后再来看</van-loading>
          <van-empty v-else image="error" description="建议生成失败，系统稍后会自动重试"><van-button type="primary" @click="load">刷新状态</van-button></van-empty>
        </section>
        <van-notice-bar wrapable :scrollable="false" text="本建议不能替代医生诊断。若指标明显异常或身体不适，请尽快就医。" />
      </LoadState>
    </main>
  </div>
</template>

<style scoped>
.guidance-detail{background:linear-gradient(180deg,#edf6f4,var(--canvas) 340px)}.guidance-hero{display:flex;align-items:center;gap:15px;padding:22px;margin-bottom:13px;border-radius:23px;color:#fff;background:linear-gradient(135deg,#173b57,#176b68)}.hero-icon{display:grid;width:57px;height:57px;place-items:center;border-radius:18px;background:rgba(255,255,255,.14);font-size:30px}.guidance-hero span{font-size:.76rem;opacity:.75}.guidance-hero h1{margin:3px 0;font-size:1.55rem}.guidance-hero p{margin:0;color:rgba(255,255,255,.75);font-size:.78rem}.status-card{display:flex;align-items:center;justify-content:space-between}.status-card span{display:block;color:var(--muted);font-size:.75rem}.status-card strong{display:block;margin-top:4px}.article-card{margin-top:13px}.article-card h2{margin:0 0 13px;font-size:1.16rem}.article-card small{color:var(--muted)}.waiting-card{margin-top:13px;padding:35px 18px}.guidance-detail .van-notice-bar{margin-top:13px;border-radius:14px}
</style>
