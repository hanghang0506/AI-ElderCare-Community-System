<script setup>
import { onMounted, reactive, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/profile'
import { formatDateTime, pageList } from '@/utils/format'
const loading=ref(true),error=ref(''),balance=ref(0),rows=ref([]),finished=ref(false),query=reactive({pageNum:1,pageSize:15})
async function load(reset=true){if(reset){loading.value=true;query.pageNum=1}try{const [b,p]=await Promise.all([api.getPointsBalance(),api.getPointsRecords(query)]);balance.value=b?.balance||0;rows.value=pageList(p);finished.value=rows.value.length>=Number(p?.total||0)}catch(e){error.value=e.message}finally{loading.value=false}}
async function more(){query.pageNum++;const p=await api.getPointsRecords(query);rows.value.push(...pageList(p));finished.value=rows.value.length>=Number(p?.total||0)}
onMounted(load)
</script>
<template><div><PageNav title="我的积分" /><main class="sub-page"><section class="hero"><span>当前积分余额</span><strong>{{ balance }} <small style="font-size:.8rem">积分</small></strong><p>报名体检时按套餐价格扣减积分</p></section><div class="section-head"><h2>积分明细</h2></div><LoadState :loading="loading" :error="error" :empty="!rows.length" @retry="load"><van-list :finished="finished" finished-text="没有更多记录了" @load="more"><article v-for="item in rows" :key="item.id" class="list-card" style="display:flex;justify-content:space-between;align-items:center"><div><h3 class="list-title">{{ item.reason||item.type }}</h3><span style="color:var(--muted);font-size:.8rem">{{ formatDateTime(item.createTime) }} · 余额 {{ item.balanceAfter }}</span></div><strong :style="{color:item.changeAmount>=0?'var(--success)':'var(--danger)',fontSize:'1.15rem'}">{{ item.changeAmount>=0?'+':'' }}{{ item.changeAmount }}</strong></article></van-list></LoadState></main></div></template>
