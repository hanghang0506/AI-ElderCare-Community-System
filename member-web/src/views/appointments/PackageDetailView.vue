<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/appointments'
import { requestId } from '@/utils/format'
import { confirmAction } from '@/utils/confirm'
const route=useRoute(),router=useRouter(),loading=ref(true),error=ref(''),item=ref({}),slots=ref([]),date=ref(new Date().toISOString().slice(0,10)),selected=ref(null),booking=ref(false)
// 后端预约时段使用 AVAILABLE/FULL/CLOSED；只有 AVAILABLE 且仍有名额时允许会员选择。
const isBookable=(slot)=>slot?.status==='AVAILABLE'&&slot.remainingCount>0
const selectedSlot=computed(()=>slots.value.find(slot=>slot.id===selected.value))
const canBook=computed(()=>isBookable(selectedSlot.value))
async function load(){loading.value=true;try{item.value=await api.getPackage(route.params.id);await loadSlots()}catch(e){error.value=e.message}finally{loading.value=false}}
async function loadSlots(){selected.value=null;slots.value=await api.getSlots(route.params.id,date.value)||[]}
async function book(){if(!canBook.value)return;const slot=selectedSlot.value;if(!await confirmAction({title:'确认预约体检？',message:`将扣除 ${item.value.price} 积分，预约时间为 ${date.value} ${slot.timeRange}。`}))return;booking.value=true;try{const result=await api.createAppointment({slotId:selected.value,requestId:requestId('appointment')});showSuccessToast(result?.duplicate?'该预约已提交，请勿重复操作':'预约成功');router.replace(`/appointments/${result.appointmentId}`)}finally{booking.value=false}}
onMounted(load)
</script>
<template><div><PageNav title="套餐详情" /><main class="sub-page"><LoadState :loading="loading" :error="error" @retry="load"><van-image v-if="item.coverUrl" width="100%" height="210" radius="22" fit="cover" :src="item.coverUrl" /><section class="card card-body" :style="{marginTop:item.coverUrl?'12px':'0'}"><h1 style="margin:0;font-size:1.45rem">{{ item.name }}</h1><div style="margin:10px 0;color:var(--brand);font-size:1.4rem;font-weight:800">{{ item.price }} <small style="font-size:.8rem">积分</small></div><p style="color:var(--muted);line-height:1.7">{{ item.description }}</p><van-divider /><strong>适合人群</strong><p style="color:var(--muted);line-height:1.7">{{ item.suitablePeople||'请根据自身情况选择' }}</p><strong>检查项目</strong><div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:11px"><van-tag v-for="name in item.items||[]" :key="name" type="primary" plain size="medium">{{ name }}</van-tag></div></section><div class="section-head"><h2>选择预约时间</h2></div><section class="form-card"><van-field v-model="date" type="date" label="预约日期" :min="new Date().toISOString().slice(0,10)" @change="loadSlots" /><div style="padding:14px 16px"><p style="margin:0 0 12px;color:var(--muted);font-size:.86rem">请选择还有名额的时段</p><van-radio-group v-model="selected"><van-cell-group inset><van-cell v-for="slot in slots" :key="slot.id" clickable :title="slot.timeRange" :label="`剩余 ${slot.remainingCount} 个名额`" :disabled="!isBookable(slot)" @click="isBookable(slot)&&(selected=slot.id)"><template #right-icon><van-radio :name="slot.id" :disabled="!isBookable(slot)" /></template></van-cell></van-cell-group></van-radio-group><van-empty v-if="!slots.length" image-size="80" description="该日期暂无预约时段" /></div></section><div class="sticky-action"><van-button type="primary" :disabled="!canBook" :loading="booking" @click="book">确认预约并扣除 {{ item.price }} 积分</van-button></div></LoadState></main></div></template>
