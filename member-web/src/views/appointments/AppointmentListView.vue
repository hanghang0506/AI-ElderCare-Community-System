<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import AppCard from '@/components/AppCard.vue'
import * as api from '@/api/appointments'
import { pageList } from '@/utils/format'
const loading=ref(true),error=ref(''),rows=ref([]),active=ref('')
async function load(){loading.value=true;try{rows.value=pageList(await api.getAppointments({status:active.value||undefined,pageNum:1,pageSize:50}))}catch(e){error.value=e.message}finally{loading.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="我的预约" right-text="预约体检" @right="$router.push('/packages')" /><van-tabs v-model:active="active" @change="load"><van-tab title="全部" name="" /><van-tab title="待确认" name="PENDING" /><van-tab title="已确认" name="CONFIRMED" /><van-tab title="已完成" name="COMPLETED" /></van-tabs><main class="sub-page"><LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="暂无相关预约" @retry="load"><router-link v-for="item in rows" :key="item.id" :to="`/appointments/${item.id}`" style="display:block;margin-bottom:12px"><AppCard :item="item" kind="appointment" /></router-link></LoadState></main></div></template>
