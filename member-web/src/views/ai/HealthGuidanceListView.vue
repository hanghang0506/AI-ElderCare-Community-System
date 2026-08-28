<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/guidance'
import { formatDateTime, guidanceStatusLabel, healthIndicatorLabel, plainMessageContent, statusType } from '@/utils/format'

const loading = ref(true), error = ref(''), rows = ref([])
async function load() {
  loading.value = true; error.value = ''
  try { rows.value = await api.getGuidanceList() || [] }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <div>
    <PageNav title="健康建议" />
    <main class="sub-page guidance-page">
      <van-notice-bar wrapable :scrollable="false" text="系统会根据您录入的健康指标生成个性化建议；AI 内容仅供健康管理参考。" />
      <LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="暂无健康建议" @retry="load">
        <router-link v-for="item in rows" :key="item.id" :to="`/health-guidance/${item.id}`" class="guidance-item">
          <div class="indicator-icon"><van-icon name="smile-comment-o" /></div>
          <div class="guidance-main">
            <div class="guidance-head"><h2><span v-if="!item.isRead" class="unread-dot" />{{ healthIndicatorLabel(item.indicator) }}健康建议</h2><van-tag :type="statusType(item.status)">{{ guidanceStatusLabel(item.status) }}</van-tag></div>
            <p>{{ plainMessageContent(item.content) || '建议正在生成，请稍后查看。' }}</p>
            <small>异常日期 {{ item.abnormalDate }} · {{ formatDateTime(item.createTime) }}</small>
          </div>
        </router-link>
      </LoadState>
    </main>
  </div>
</template>

<style scoped>
.guidance-page{background:linear-gradient(180deg,#edf6f4,var(--canvas) 300px)}.guidance-page>.van-notice-bar{margin-bottom:14px;border-radius:14px}.guidance-item{display:flex;gap:12px;padding:16px;margin-bottom:12px;border:1px solid #d7e7e3;border-radius:19px;background:#fff;box-shadow:0 5px 17px rgba(21,42,56,.04)}.indicator-icon{display:grid;flex:0 0 43px;width:43px;height:43px;place-items:center;border-radius:14px;color:var(--brand);background:var(--brand-soft);font-size:23px}.guidance-main{min-width:0;flex:1}.guidance-head{display:flex;align-items:flex-start;justify-content:space-between;gap:7px}.guidance-head h2{display:flex;align-items:center;gap:7px;margin:2px 0 0;font-size:1rem}.unread-dot{flex:0 0 9px;width:9px;height:9px;border-radius:50%;background:var(--accent)}.guidance-item p{display:-webkit-box;overflow:hidden;margin:9px 0 7px;color:#40555f;font-size:.84rem;line-height:1.65;-webkit-line-clamp:2;-webkit-box-orient:vertical}.guidance-item small{color:var(--muted);font-size:.7rem}
</style>
