<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
const route = useRoute(), router = useRouter()
const active = computed({ get: () => route.meta.tab || 'home', set: (name) => router.push({ name }) })
</script>
<template>
  <main><router-view /></main>
  <van-tabbar v-model="active" route safe-area-inset-bottom active-color="#176b68" inactive-color="#60717c" placeholder>
    <van-tabbar-item replace to="/home" name="home" icon="wap-home-o">首页</van-tabbar-item>
    <van-tabbar-item replace to="/health" name="health" icon="chart-trending-o">健康</van-tabbar-item>
    <van-tabbar-item replace to="/ai" name="ai" icon="chat-o" class="ai-tab">AI 助手</van-tabbar-item>
    <van-tabbar-item replace to="/activities" name="activities" icon="friends-o">活动</van-tabbar-item>
    <van-tabbar-item replace to="/profile" name="profile" icon="user-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<style scoped>
:deep(.van-tabbar) { width: min(100%, 520px); left: 50%; transform: translateX(-50%); height: 70px; border-radius: 22px 22px 0 0; box-shadow: 0 -8px 28px rgba(21,42,56,.09); }
:deep(.van-tabbar-item) { min-width: 68px; font-size: 14px; font-weight: 650; }:deep(.van-tabbar-item__icon) { font-size: 24px; }
:deep(.ai-tab .van-tabbar-item__icon) { display:grid;width:46px;height:46px;place-items:center;margin-top:-22px;border:5px solid var(--canvas);border-radius:50%;color:#fff;background:linear-gradient(135deg,var(--brand-dark),var(--brand));box-shadow:0 7px 17px rgba(23,107,104,.28);font-size:24px; }
:deep(.ai-tab .van-tabbar-item__text) { margin-top:2px;font-weight:800; }
</style>
