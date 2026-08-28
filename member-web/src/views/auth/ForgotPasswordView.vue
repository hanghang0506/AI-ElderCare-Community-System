<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import * as api from '@/api/auth'
const router=useRouter(),sending=ref(false),saving=ref(false),countdown=ref(0)
const form=reactive({phone:'',email:'',code:'',newPassword:'',confirmPassword:''})
const digitsOnly=(value)=>String(value||'').replace(/\D/g,'').slice(0,11)
const normalizePhone=(event)=>{form.phone=digitsOnly(event?.target?.value??form.phone)}
async function send(){sending.value=true;try{await api.sendResetCode({phone:form.phone,email:form.email});showSuccessToast('验证码已发送至邮箱');countdown.value=30;const timer=setInterval(()=>{countdown.value--;if(countdown.value<=0)clearInterval(timer)},1000)}finally{sending.value=false}}
async function submit(){if(form.newPassword!==form.confirmPassword)return showFailToast('两次输入的密码不一致');saving.value=true;try{await api.resetPassword({email:form.email,code:form.code,newPassword:form.newPassword});showSuccessToast('密码已重置，请重新登录');router.replace('/login')}finally{saving.value=false}}
</script>
<template>
  <main class="auth-page">
    <div class="auth-brand"><router-link class="mark" to="/login"><van-icon name="arrow-left" /></router-link><div><strong>找回密码</strong><span>手机号和绑定邮箱双重确认</span></div></div>
    <h1>重置密码</h1><p>验证码发送间隔 30 秒，同一账号每天最多发送 10 次。</p>
    <van-form class="auth-form" @submit="submit">
      <van-field v-model="form.phone" type="tel" inputmode="numeric" label="手机号" maxlength="20" placeholder="注册手机号" :rules="[{required:true,message:'请输入手机号'},{pattern:/^1[3-9]\d{9}$/,message:'请输入正确的 11 位手机号'}]" @blur="normalizePhone" />
      <van-field v-model="form.email" type="email" label="绑定邮箱" placeholder="账号绑定的邮箱" :rules="[{required:true,message:'请输入邮箱'}]" />
      <van-field v-model="form.code" type="digit" label="邮箱验证码" maxlength="6" placeholder="6 位验证码" :rules="[{required:true,message:'请输入邮箱验证码'}]"><template #button><van-button size="small" type="primary" :disabled="countdown>0" :loading="sending" @click="send">{{ countdown>0?`${countdown}秒后重发`:'发送验证码' }}</van-button></template></van-field>
      <van-field v-model="form.newPassword" type="password" label="新密码" placeholder="6～32 位" :rules="[{required:true,message:'请输入新密码'}]" />
      <van-field v-model="form.confirmPassword" type="password" label="确认密码" placeholder="再次输入新密码" :rules="[{required:true,message:'请确认新密码'}]" />
      <div class="form-actions"><van-button class="primary-button" type="primary" native-type="submit" :loading="saving">确认重置</van-button></div>
    </van-form>
  </main>
</template>
