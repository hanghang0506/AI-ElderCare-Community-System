<script setup>
import { useRouter } from 'vue-router'
defineProps({ title: { type: String, required: true }, rightText: { type: String, default: '' } })
const emit = defineEmits(['right'])
const router = useRouter()
</script>
<template><van-nav-bar :title="title" left-arrow :right-text="rightText" safe-area-inset-top @click-left="router.back()" @click-right="emit('right')" /></template>
