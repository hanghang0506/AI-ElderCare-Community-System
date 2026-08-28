<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { useAuthStore } from '@/stores/auth'
import * as api from '@/api/profile'
import { genderLabel, levelLabel, levelClass } from '@/utils/format'
import { confirmAction } from '@/utils/confirm'
const router=useRouter(),auth=useAuthStore(),loading=ref(true),profile=ref({}),uploading=ref(false)
async function load(){loading.value=true;try{profile.value=await api.getProfile()}finally{loading.value=false}}
async function upload(fileItem){uploading.value=true;try{const result=await api.uploadAvatar(fileItem.file);profile.value.avatar=result;showSuccessToast('头像已更新')}finally{uploading.value=false}}
async function logout(){if(!await confirmAction({title:'确认退出登录？',message:'退出后需要重新输入手机号、密码和验证码。',confirmButtonText:'退出登录'}))return;await auth.signOut();showSuccessToast('已安全退出');router.replace('/login')}
onMounted(load)
</script>
<template>
  <div class="page top-safe">
    <h1 class="page-title">我的</h1><p class="page-desc">管理个人资料和账号安全</p>
    <van-skeleton v-if="loading" title avatar :row="4" />
    <template v-else>
      <section class="card card-body" style="display:flex;align-items:center;gap:16px">
        <van-uploader :after-read="upload" :disabled="uploading" accept="image/jpeg,image/png,image/webp" :max-size="5*1024*1024" @oversize="showFailToast('头像不能超过 5MB')"><van-image round width="76" height="76" fit="cover" :src="profile.avatar?.url"><template #error><van-icon name="user-circle-o" size="58" color="#60717c" /></template></van-image></van-uploader>
        <div><h2 style="margin:0 0 7px;font-size:1.25rem">{{ profile.realName || '未填写姓名' }}</h2><span :class="levelClass(profile.memberLevel)">{{ levelLabel(profile.memberLevel) }}</span><p style="margin:9px 0 0;color:var(--muted);font-size:.85rem">{{ profile.phone }}</p></div>
      </section>
      <div class="grid-2" style="margin-top:12px"><router-link class="quick-card" to="/points"><van-icon name="points" /><strong>{{ profile.points || 0 }} 积分</strong><small>查看积分明细</small></router-link><router-link class="quick-card" to="/messages"><van-icon name="comment-o" /><strong>站内消息</strong><small>通知和健康提醒</small></router-link></div>
      <div class="section-head"><h2>个人资料</h2><router-link to="/profile/edit">编辑</router-link></div>
      <section class="card"><van-cell title="姓名" :value="profile.realName||'未填写'" /><van-cell title="性别" :value="genderLabel(profile.gender)" /><van-cell title="身高" :value="profile.height?`${profile.height} cm`:'未填写'" /><van-cell title="紧急联系人" :value="profile.emergencyContact||'未填写'" /></section>
      <div class="section-head"><h2>账号与服务</h2></div>
      <section class="card"><van-cell title="修改密码" icon="shield-o" is-link to="/profile/password" /><van-cell title="我的预约" icon="calendar-o" is-link to="/appointments" /><van-cell title="评测记录" icon="records-o" is-link to="/assessments/history" /></section>
      <van-button class="danger-button" plain style="margin-top:24px" @click="logout">退出登录</van-button>
    </template>
  </div>
</template>
