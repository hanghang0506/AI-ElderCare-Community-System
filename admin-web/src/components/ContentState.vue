<script setup>
import { RefreshRight, Search } from '@element-plus/icons-vue'
defineProps({ loading: Boolean, error: { type: String, default: '' }, empty: Boolean, emptyText: { type: String, default: '暂无数据' } })
defineEmits(['retry'])
</script>

<template>
  <div v-if="loading" class="state skeleton-state" aria-label="正在加载">
    <div v-for="n in 5" :key="n" class="skeleton-block" :style="{ width: `${96 - n * 6}%` }" />
  </div>
  <div v-else-if="error" class="state">
    <el-icon :size="30"><RefreshRight /></el-icon>
    <strong>数据加载失败</strong><span>{{ error }}</span>
    <el-button @click="$emit('retry')">重新加载</el-button>
  </div>
  <div v-else-if="empty" class="state">
    <el-icon :size="30"><Search /></el-icon>
    <strong>{{ emptyText }}</strong><span>调整筛选条件或新建一条记录</span>
  </div>
  <slot v-else />
</template>

<style scoped>
.state { min-height: 250px; display: grid; place-items: center; align-content: center; gap: 10px; color: var(--muted); text-align: center; }
.state strong { color: var(--ink); font-size: 16px; }
.state span { font-size: 13px; }
.skeleton-state { justify-items: stretch; padding: 22px; }
.skeleton-block { height: 36px; }
</style>
