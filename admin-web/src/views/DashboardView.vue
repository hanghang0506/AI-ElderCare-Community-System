<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, PieChart } from 'echarts/charts'
import { GraphicComponent, GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Calendar, CircleCheck, Refresh, Tickets, User, UserFilled } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import ContentState from '@/components/ContentState.vue'
import { getDashboardSummary } from '@/api/dashboard'

echarts.use([BarChart, PieChart, GraphicComponent, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const loading = ref(true)
const error = ref('')
const data = ref(null)
const barRef = ref()
const pieRef = ref()
let barChart
let pieChart
let resizeObserver

const cards = computed(() => data.value ? [
  { label: '会员总数', value: data.value.totalMembers, note: '社区累计档案', icon: UserFilled, tone: 'indigo' },
  { label: '今日新增', value: data.value.todayNewMembers, note: '新注册会员', icon: User, tone: 'blue' },
  { label: '今日预约', value: data.value.todayAppointments, note: '新建体检预约', icon: Tickets, tone: 'violet' },
  { label: '活动报名', value: data.value.todayActivityRegistrations, note: '今日报名人次', icon: Calendar, tone: 'amber' },
  { label: '待完成预约', value: data.value.pendingAppointments, note: '待处理与已确认', icon: CircleCheck, tone: 'emerald' },
] : [])

function renderCharts() {
  if (!data.value || !barRef.value || !pieRef.value) return
  const style = getComputedStyle(document.documentElement)
  const ink = style.getPropertyValue('--ink').trim()
  const muted = style.getPropertyValue('--muted').trim()
  const line = style.getPropertyValue('--line').trim()
  const accent = style.getPropertyValue('--accent').trim()
  barChart ||= echarts.init(barRef.value)
  pieChart ||= echarts.init(pieRef.value)
  barChart.setOption({
    grid: { top: 26, right: 16, bottom: 28, left: 46 },
    tooltip: { trigger: 'axis', borderWidth: 0 },
    xAxis: { type: 'category', data: ['新会员', '新预约', '活动报名', '待完成'], axisLine: { lineStyle: { color: line } }, axisLabel: { color: muted } },
    yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: line } }, axisLabel: { color: muted } },
    series: [{ type: 'bar', barWidth: 22, data: [data.value.todayNewMembers, data.value.todayAppointments, data.value.todayActivityRegistrations, data.value.pendingAppointments], itemStyle: { color: accent, borderRadius: [7, 7, 2, 2] }, emphasis: { itemStyle: { color: '#0f625c' } } }],
  })
  const completedToday = Math.max(0, data.value.todayAppointments - data.value.pendingAppointments)
  pieChart.setOption({
    tooltip: { trigger: 'item' }, legend: { bottom: 0, textStyle: { color: muted } },
    series: [{ type: 'pie', radius: ['54%', '76%'], center: ['50%', '43%'], label: { show: false }, data: [
      { name: '待完成', value: data.value.pendingAppointments, itemStyle: { color: accent } },
      { name: '今日其他预约', value: completedToday, itemStyle: { color: line } },
    ], emptyCircleStyle: { color: line }, emphasis: { scaleSize: 5 } }],
    graphic: [{ type: 'text', left: 'center', top: '33%', style: { text: String(data.value.pendingAppointments || 0), fill: ink, fontSize: 30, fontWeight: 700 } }, { type: 'text', left: 'center', top: '48%', style: { text: '待完成', fill: muted, fontSize: 12 } }],
  })
}

async function load() {
  loading.value = true; error.value = ''
  try {
    data.value = await getDashboardSummary()
    // ContentState 在 loading=false 后才挂载图表容器，必须先结束加载再初始化 ECharts。
    loading.value = false
    await nextTick(); renderCharts()
  }
  catch (e) { error.value = e.message; loading.value = false }
}

onMounted(async () => {
  await load()
  resizeObserver = new ResizeObserver(() => { barChart?.resize(); pieChart?.resize() })
  if (barRef.value) resizeObserver.observe(barRef.value)
  if (pieRef.value) resizeObserver.observe(pieRef.value)
})
onBeforeUnmount(() => { resizeObserver?.disconnect(); barChart?.dispose(); pieChart?.dispose() })
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="运营总览" description="掌握今日社区服务进展和待处理事项">
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新数据</el-button>
    </PageHeader>

    <ContentState :loading="loading" :error="error" @retry="load">
      <section class="metrics-grid">
        <article v-for="card in cards" :key="card.label" class="metric" :class="`tone-${card.tone}`">
          <div class="metric-icon"><el-icon><component :is="card.icon" /></el-icon></div>
          <div><span>{{ card.label }}</span><strong class="mono-num">{{ card.value ?? 0 }}</strong><small>{{ card.note }}</small></div>
        </article>
      </section>

      <section class="chart-grid">
        <article class="surface panel chart-wide"><header><div><h2>今日业务量</h2><p>新增与待处理数据对比</p></div></header><div ref="barRef" class="chart" /></article>
        <article class="surface panel"><header><div><h2>预约处理</h2><p>待完成预约占比</p></div></header><div ref="pieRef" class="chart" /></article>
      </section>

      <section class="surface insight">
        <div class="insight-copy"><span>今日建议</span><h2>{{ data?.pendingAppointments ? `尚有 ${data.pendingAppointments} 笔预约需要跟进` : '当前没有积压预约' }}</h2><p>优先确认即将到期的体检预约，并检查报告上传情况。</p></div>
        <el-button type="primary" @click="$router.push('/appointments')">处理预约</el-button>
      </section>
    </ContentState>
  </div>
</template>

<style scoped>
.metrics-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 14px; margin-bottom: 18px; }
.metric { min-height: 132px; display: flex; align-items: flex-start; gap: 14px; padding: 20px; border: 1px solid var(--line); border-radius: var(--radius-card); background: var(--surface); box-shadow: 0 1px 2px rgba(20,24,35,.02); transition: transform .18s ease, box-shadow .18s ease; }
.metric:hover { transform: translateY(-2px); box-shadow: var(--shadow); }
.metric-icon { width: 40px; height: 40px; display: grid; place-items: center; flex: 0 0 auto; border-radius: 11px; color: #5b5bd6; background: #eeeeff; }
.tone-blue .metric-icon { color: #3779d6; background: #eaf3ff; }
.tone-violet .metric-icon { color: #8752cf; background: #f3ebff; }
.tone-amber .metric-icon { color: #b9771e; background: #fff4df; }
.tone-emerald .metric-icon { color: #29866f; background: #e7f7f1; }
.metric div:last-child { display: grid; gap: 5px; }.metric span { color: var(--muted); font-size: 12px; }
.metric strong { font-size: clamp(27px, 2.2vw, 36px); letter-spacing: -.04em; line-height: 1.1; }.metric small { color: #9a9fab; font-size: 11px; line-height: 1.4; }
.chart-grid { display: grid; grid-template-columns: 1.6fr .8fr; gap: 16px; }.chart-grid header h2 { margin: 0; font-size: 17px; }.chart-grid header p { margin: 5px 0 0; color: var(--muted); font-size: 12px; }.chart { height: 300px; margin-top: 8px; }
.insight { display: flex; align-items: center; justify-content: space-between; gap: 30px; margin-top: 18px; padding: 24px 28px; overflow: hidden; background: linear-gradient(120deg, var(--surface) 15%, #f0f0ff); }
.insight-copy span { color: var(--accent); font-size: 11px; font-weight: 700; }.insight h2 { margin: 7px 0; font-size: 20px; }.insight p { margin: 0; color: var(--muted); font-size: 13px; }
@media(max-width:1200px){.metrics-grid{grid-template-columns:repeat(3,1fr)}.chart-grid{grid-template-columns:1fr}}
@media(max-width:700px){.metrics-grid{grid-template-columns:1fr 1fr}.metric{min-height:125px;padding:16px;flex-direction:column}.metric strong{font-size:28px}.chart{height:260px}.insight{align-items:flex-start;flex-direction:column}}
</style>
