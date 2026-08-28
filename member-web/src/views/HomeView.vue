<script setup>
import { onMounted, ref } from 'vue'
import * as profileApi from '@/api/profile'
import * as messageApi from '@/api/messages'
import { levelLabel, levelClass } from '@/utils/format'
const loading=ref(true),profile=ref({}),points=ref({balance:0}),unread=ref(0)
async function load(){loading.value=true;const [p,b,u]=await Promise.allSettled([profileApi.getProfile(),profileApi.getPointsBalance(),messageApi.unreadCount()]);if(p.status==='fulfilled')profile.value=p.value;if(b.status==='fulfilled')points.value=b.value;if(u.status==='fulfilled')unread.value=u.value?.unreadCount||0;loading.value=false}
onMounted(load)
</script>
<template>
  <div class="page top-safe">
    <header style="display:flex;justify-content:space-between;align-items:center;margin-bottom:17px"><div><span :class="levelClass(profile.memberLevel)">{{ levelLabel(profile.memberLevel) }}</span><h1 class="page-title" style="margin-top:8px">{{ profile.realName ? `${profile.realName}，您好` : '您好，欢迎回家' }}</h1></div><router-link to="/messages" aria-label="查看消息"><van-badge :content="unread||''" max="99"><div style="display:grid;width:50px;height:50px;place-items:center;border:1px solid var(--line);border-radius:16px;background:#fff"><van-icon name="bell" size="25" /></div></van-badge></router-link></header>
    <van-skeleton v-if="loading" title :row="3" />
    <template v-else>
      <section class="hero"><span style="font-size:.84rem;opacity:.75">我的可用积分</span><strong>{{ points.balance ?? profile.points ?? 0 }} <small style="font-size:.8rem;font-weight:500">积分</small></strong><p>健康评测、社区签到都可以获得积分</p></section>
      <div class="section-head"><h2>常用服务</h2><span style="color:var(--muted);font-size:.8rem">点击即可办理</span></div>
      <section class="grid-2">
        <router-link class="quick-card" to="/health/new"><van-icon name="add-o" /><strong>记录健康</strong><small>血压、血糖和体重</small></router-link>
        <router-link class="quick-card" to="/packages"><van-icon name="notes-o" /><strong>预约体检</strong><small>选择套餐和时间</small></router-link>
        <router-link class="quick-card" to="/assessments"><van-icon name="records-o" /><strong>健康评测</strong><small>获取 AI 健康建议</small></router-link>
        <router-link class="quick-card" to="/activities"><van-icon name="friends-o" /><strong>社区活动</strong><small>报名参与邻里活动</small></router-link>
      </section>
      <div class="section-head"><h2>我的事务</h2></div>
      <section class="card"><van-cell title="我的预约" icon="calendar-o" is-link to="/appointments" label="查看预约时间和体检报告" /><van-cell title="我的活动" icon="friends-o" is-link to="/activities/mine" label="查看报名和签到状态" /><van-cell title="健康建议" icon="smile-comment-o" is-link to="/health" label="了解最近的健康趋势" /></section>
    </template>
  </div>
</template>
