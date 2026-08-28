<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/messages'
import { formatDateTime, messageTypeLabel, messageTypeType, plainMessageContent } from '@/utils/format'
const route=useRoute(),loading=ref(true),error=ref(''),item=ref({})
async function load(){loading.value=true;try{item.value=await api.getMessage(route.params.id);if(!item.value.isRead){await api.readMessage(route.params.id);item.value.isRead=1}}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="消息详情" /><main class="sub-page"><LoadState :loading="loading" :error="error" @retry="load"><article class="card card-body"><van-tag :type="messageTypeType(item.type)" plain>{{ messageTypeLabel(item.type) }}</van-tag><h1 style="margin:14px 0 7px;font-size:1.45rem;line-height:1.4">{{ item.title }}</h1><time style="color:var(--muted);font-size:.82rem">{{ formatDateTime(item.createTime) }}</time><van-divider /><div class="article-content">{{ plainMessageContent(item.content) }}</div></article></LoadState></main></div></template>
