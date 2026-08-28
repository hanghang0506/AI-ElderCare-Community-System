<script setup>
defineProps({ loading: Boolean, empty: Boolean, error: { type: String, default: '' }, emptyText: { type: String, default: '暂无数据' } })
defineEmits(['retry'])
</script>
<template>
  <div v-if="loading" class="empty-wrap"><van-skeleton title :row="4" /></div>
  <div v-else-if="error" class="empty-wrap"><van-empty image="error" :description="error"><van-button type="primary" size="small" @click="$emit('retry')">重新加载</van-button></van-empty></div>
  <div v-else-if="empty" class="empty-wrap"><van-empty :description="emptyText" /></div>
  <slot v-else />
</template>
