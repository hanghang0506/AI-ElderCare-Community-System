<script setup>
import { statusLabel, statusType, formatDateTime } from '@/utils/format'
defineProps({ item: { type: Object, required: true }, kind: { type: String, default: 'activity' } })
</script>
<template>
  <article class="list-card">
    <div style="display:flex;gap:13px">
      <van-image v-if="item.coverUrl" width="86" height="86" radius="14" fit="cover" :src="item.coverUrl" />
      <div style="min-width:0;flex:1">
        <h3 class="list-title">{{ item.title || item.name || item.packageName }}</h3>
        <div class="list-meta">
          <span v-if="item.location"><van-icon name="location-o" />{{ item.location }}</span>
          <span v-if="item.activityStart"><van-icon name="clock-o" />{{ formatDateTime(item.activityStart) }}</span>
          <span v-if="item.appointDate"><van-icon name="calendar-o" />{{ item.appointDate }} {{ item.timeRange }}</span>
          <span v-if="item.price != null"><van-icon name="points" />{{ item.price }} 积分</span>
        </div>
      </div>
    </div>
    <div class="status-row">
      <van-tag :type="statusType(item.registrationStatus || item.status || item.activityStatus)">{{ statusLabel(item.registrationStatus || item.status || item.activityStatus) }}</van-tag>
      <span class="text-link">查看详情 <van-icon name="arrow" /></span>
    </div>
  </article>
</template>
