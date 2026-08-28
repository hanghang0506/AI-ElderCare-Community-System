<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import * as api from '@/api/profile'
import { confirmAction } from '@/utils/confirm'
const router=useRouter(),saving=ref(false),form=reactive({oldPassword:'',newPassword:'',confirmPassword:''})
async function submit(){if(form.newPassword!==form.confirmPassword)return showFailToast('两次输入的新密码不一致');if(!await confirmAction({title:'确认修改密码？',message:'修改成功后，请使用新密码登录。'}))return;saving.value=true;try{await api.changePassword(form);showSuccessToast('密码修改成功');router.back()}finally{saving.value=false}}
</script>
<template><div><PageNav title="修改密码" /><main class="sub-page"><van-notice-bar wrapable :scrollable="false" text="为保证账号安全，新密码请设置为 6～32 位，并避免与其他网站使用相同密码。" /><van-form class="form-card" style="margin-top:14px" @submit="submit"><van-field v-model="form.oldPassword" type="password" label="原密码" placeholder="请输入原密码" :rules="[{required:true,message:'请输入原密码'}]" /><van-field v-model="form.newPassword" type="password" label="新密码" placeholder="6～32 位" :rules="[{required:true,message:'请输入新密码'},{pattern:/^.{6,32}$/,message:'密码长度应为 6～32 位'}]" /><van-field v-model="form.confirmPassword" type="password" label="确认新密码" placeholder="请再次输入" :rules="[{required:true,message:'请再次输入新密码'}]" /><div class="form-actions"><van-button class="primary-button" type="primary" native-type="submit" :loading="saving">确认修改</van-button></div></van-form></main></div></template>
