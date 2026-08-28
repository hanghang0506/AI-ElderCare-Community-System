<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import AppCard from '@/components/AppCard.vue'
import * as api from '@/api/activities'
import { pageList } from '@/utils/format'
const loading=ref(true),error=ref(''),rows=ref([]),active=ref('')
async function load(){loading.value=true;try{rows.value=pageList(await api.getMyActivities({status:active.value||undefined,pageNum:1,pageSize:50}))}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="我的活动" /><van-tabs v-model:active="active" @change="load"><van-tab title="全部" name="" /><van-tab title="报名中" name="REGISTRATING" /><van-tab title="进行中" name="IN_PROGRESS" /><van-tab title="已结束" name="ENDED" /></van-tabs><main class="sub-page"><LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="还没有报名活动" @retry="load"><router-link v-for="item in rows" :key="item.registrationId" :to="`/activities/${item.activityId}`" style="display:block;margin-bottom:12px"><AppCard :item="item" /></router-link></LoadState></main></div></template>
