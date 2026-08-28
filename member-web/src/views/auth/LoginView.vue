<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { useAuthStore } from '@/stores/auth'
import { captchaUrl } from '@/api/auth'

const route = useRoute(), router = useRouter(), auth = useAuthStore()
const loading = ref(false), captchaFailed = ref(false), captchaId = ref(`member-login-${Date.now()}`)
const form = reactive({ phone: '', password: '', captchaId: captchaId.value, captcha: '' })
const digitsOnly = (value) => String(value || '').replace(/\D/g, '').slice(0, 11)
const normalizePhone = (event) => { form.phone = digitsOnly(event?.target?.value ?? form.phone) }
function refreshCaptcha() { captchaId.value = `member-login-${Date.now()}`; form.captchaId = captchaId.value; form.captcha = ''; captchaFailed.value = false }
async function submit() {
  loading.value = true
  try { await auth.signIn(form); showSuccessToast('登录成功'); router.replace(String(route.query.redirect || '/home')) }
  catch (error) { showFailToast(error.message); refreshCaptcha() }
  finally { loading.value = false }
}
</script>
<template>
  <main class="auth-page">
    <div class="auth-brand"><div class="mark">颐</div><div><strong>颐养生活</strong><span>安心、清晰、好操作</span></div></div>
    <h1>欢迎回来</h1><p>登录后查看健康记录、社区活动和体检预约。</p>
    <van-form class="auth-form" @submit="submit">
      <van-field v-model="form.phone" name="phone" type="tel" inputmode="numeric" label="手机号" maxlength="20" placeholder="请输入手机号" :rules="[{ required:true,message:'请输入手机号' },{ pattern:/^1[3-9]\d{9}$/,message:'请输入正确的 11 位手机号' }]" @blur="normalizePhone" />
      <van-field v-model="form.password" name="password" type="password" label="密码" placeholder="请输入密码" :rules="[{ required:true,message:'请输入密码' }]" />
      <div class="captcha-row">
        <van-field v-model="form.captcha" name="captcha" label="验证码" maxlength="4" placeholder="图中字符" :rules="[{ required:true,message:'请输入验证码' }]" />
        <button class="captcha-image" type="button" aria-label="刷新图形验证码" @click="refreshCaptcha"><span v-if="captchaFailed">加载失败<br>点击刷新</span><img v-else :src="captchaUrl(captchaId)" alt="图形验证码" @error="captchaFailed=true" /></button>
      </div>
      <div class="form-actions"><van-button class="primary-button" type="primary" native-type="submit" :loading="loading">登录</van-button></div>
    </van-form>
    <div class="auth-links"><router-link to="/register">注册新账号</router-link><router-link to="/forgot-password">忘记密码</router-link></div>
    <p class="auth-note">登录代表您同意保护个人信息并仅用于社区健康服务。</p>
  </main>
</template>
