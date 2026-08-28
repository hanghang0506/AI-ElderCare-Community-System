<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import * as api from '@/api/auth'

const router = useRouter(), loading = ref(false), captchaFailed = ref(false), captchaId = ref(`member-register-${Date.now()}`)
const form = reactive({ phone:'', email:'', realName:'', password:'', confirmPassword:'', captchaId:captchaId.value, captcha:'' })
const digitsOnly = (value) => String(value || '').replace(/\D/g, '').slice(0, 11)
const normalizePhone = (event) => { form.phone = digitsOnly(event?.target?.value ?? form.phone) }
function refreshCaptcha(){captchaId.value=`member-register-${Date.now()}`;form.captchaId=captchaId.value;form.captcha='';captchaFailed.value=false}
async function submit(){const {confirmPassword,...payload}=form;if(payload.password!==confirmPassword)return showFailToast('两次输入的密码不一致');loading.value=true;try{await api.register(payload);showSuccessToast('注册成功，已获得注册积分');router.replace('/login')}finally{loading.value=false}}
</script>
<template>
  <main class="auth-page">
    <div class="auth-brand"><router-link class="mark" to="/login"><van-icon name="arrow-left" /></router-link><div><strong>注册会员</strong><span>建立您的社区健康档案</span></div></div>
    <h1>创建账号</h1><p>请使用本人手机号注册，邮箱用于找回密码。</p>
    <van-form class="auth-form" @submit="submit">
      <van-field v-model="form.phone" type="tel" inputmode="numeric" label="手机号" maxlength="20" placeholder="11 位手机号" :rules="[{required:true,message:'请输入手机号'},{pattern:/^1[3-9]\d{9}$/,message:'请输入正确的 11 位手机号'}]" @blur="normalizePhone" />
      <van-field v-model="form.email" type="email" label="邮箱" placeholder="用于找回密码" :rules="[{required:true,message:'请输入邮箱'}]" />
      <van-field v-model="form.realName" label="真实姓名" maxlength="50" placeholder="请输入姓名" :rules="[{required:true,message:'请输入姓名'}]" />
      <van-field v-model="form.password" type="password" label="设置密码" placeholder="6～32 位" :rules="[{required:true,message:'请输入密码'},{pattern:/^.{6,32}$/,message:'密码长度应为 6～32 位'}]" />
      <van-field v-model="form.confirmPassword" type="password" label="确认密码" placeholder="请再次输入" :rules="[{required:true,message:'请确认密码'}]" />
      <div class="captcha-row"><van-field v-model="form.captcha" label="验证码" maxlength="4" placeholder="图中字符" :rules="[{required:true,message:'请输入验证码'}]" /><button class="captcha-image" type="button" @click="refreshCaptcha"><span v-if="captchaFailed">加载失败<br>点击刷新</span><img v-else :src="api.captchaUrl(captchaId)" alt="图形验证码" @error="captchaFailed=true" /></button></div>
      <div class="form-actions"><van-button class="primary-button" type="primary" native-type="submit" :loading="loading">注册并获得积分</van-button></div>
    </van-form>
  </main>
</template>
