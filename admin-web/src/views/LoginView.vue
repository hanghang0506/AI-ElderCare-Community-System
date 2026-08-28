<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, Phone, RefreshRight } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { captchaUrl } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const captchaFailed = ref(false)
const captchaKey = ref(`admin-${Date.now()}`)
const form = reactive({
  // 开发环境只预填初始化手机号，密码始终由管理员本人输入。
  phone: import.meta.env.DEV ? '13800000000' : '',
  password: '',
  captchaId: captchaKey.value,
  captcha: '',
})
const rules = {
  phone: [{ required: true, message: '请输入管理员手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captcha: [{ required: true, message: '请输入图形验证码', trigger: 'blur' }],
}

function refreshCaptcha() {
  captchaFailed.value = false
  captchaKey.value = `admin-${Date.now()}`
  form.captchaId = captchaKey.value
  form.captcha = ''
}

async function submit() {
  if (!await formRef.value.validate().catch(() => false)) return
  loading.value = true
  try {
    await auth.signIn(form)
    ElMessage.success('欢迎回来')
    const target = typeof route.query.redirect === 'string'
      && route.query.redirect.startsWith('/')
      && !route.query.redirect.startsWith('//')
      ? route.query.redirect
      : '/dashboard'
    router.replace(target)
  } catch (error) {
    ElMessage.error(error.message || '登录失败')
    refreshCaptcha()
  } finally { loading.value = false }
}
</script>

<template>
  <main class="login-page">
    <section class="brand-side">
      <div class="brand-line"><span class="brand-mark">领</span><b>颐养云</b></div>
      <div class="brand-message">
        <p class="kicker">COMMUNITY OPERATIONS</p>
        <h1>让每一份关怀<br>都被稳妥安排。</h1>
        <p>会员、体检、活动与健康服务，在一个清晰的工作台中完成协同。</p>
      </div>
      <div class="care-visual" aria-hidden="true">
        <div class="orbit orbit-one" /><div class="orbit orbit-two" />
        <div class="care-core"><span>今日运营</span><strong>稳定</strong><small>数据来自社区业务实时汇总</small></div>
      </div>
      <small class="copyright">AI 智能养老社区管理系统</small>
    </section>

    <section class="form-side">
      <div class="login-card">
        <header><span>管理端登录</span><h2>欢迎回来</h2><p>请使用 ADMIN 账号进入运营中心</p></header>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @keyup.enter="submit">
          <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" autocomplete="username" :prefix-icon="Phone" /></el-form-item>
          <el-form-item label="密码" prop="password"><el-input v-model="form.password" type="password" show-password autocomplete="current-password" :prefix-icon="Lock" /></el-form-item>
          <el-form-item label="图形验证码" prop="captcha">
            <div class="captcha-row"><el-input v-model="form.captcha" maxlength="4" placeholder="请输入图中字符" /><button type="button" class="captcha" title="刷新图形验证码" @click="refreshCaptcha"><span v-if="captchaFailed" class="captcha-error">加载失败，点击重试</span><img v-show="!captchaFailed" :src="captchaUrl(captchaKey)" alt="图形验证码" @load="captchaFailed = false" @error="captchaFailed = true" /><el-icon><RefreshRight /></el-icon></button></div>
          </el-form-item>
          <el-button type="primary" class="login-button" :loading="loading" @click="submit">进入管理中心</el-button>
        </el-form>
        <p class="security-note">身份由 JWT 验证，访问权限最终以后端校验为准</p>
      </div>
    </section>
  </main>
</template>

<style scoped>
.login-page { min-height: 100dvh; display: grid; grid-template-columns: minmax(440px, 1.05fr) minmax(480px, .95fr); background: var(--surface); }
.brand-side { position: relative; isolation: isolate; display: flex; min-height: 100dvh; flex-direction: column; justify-content: space-between; overflow: hidden; padding: clamp(30px, 4vw, 58px); color: #f4f4ff; background: #171925; }
.brand-side::before { content: ''; position: absolute; inset: 0; z-index: -1; opacity: .2; background-image: linear-gradient(rgba(255,255,255,.06) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.06) 1px, transparent 1px); background-size: 48px 48px; mask-image: linear-gradient(to bottom right, black, transparent 65%); }
.brand-line { display: flex; align-items: center; gap: 12px; font-size: 20px; letter-spacing: .08em; }
.brand-mark { width: 40px; height: 40px; display: grid; place-items: center; border-radius: 12px; color: #fff; background: linear-gradient(145deg, #7777eb, #5353c8); box-shadow: 0 10px 28px rgba(91,91,214,.32); font-weight: 900; }
.brand-message { position: relative; z-index: 2; max-width: 660px; margin-top: 30px; }
.kicker { margin: 0 0 20px !important; color: #9595e9 !important; font: 11px/1.2 "Segoe UI", sans-serif !important; letter-spacing: .2em; }
.brand-message h1 { margin: 0; font-size: clamp(40px, 5vw, 72px); line-height: 1.13; letter-spacing: -.055em; font-weight: 750; }
.brand-message p { max-width: 500px; margin: 26px 0 0; color: #aeb1c3; font-size: 16px; line-height: 1.85; }
.care-visual { position: absolute; right: clamp(-120px, -7vw, -20px); bottom: 2vh; width: min(42vw, 560px); aspect-ratio: 1; display: grid; place-items: center; }
.orbit { position: absolute; border: 1px solid rgba(134,134,232,.2); border-radius: 50%; }
.orbit-one { inset: 0; }.orbit-two { inset: 14%; border-style: dashed; }
.care-core { width: 48%; aspect-ratio: 1; display: flex; align-items: center; justify-content: center; flex-direction: column; text-align: center; border-radius: 50%; background: rgba(53,55,91,.9); border: 1px solid rgba(138,138,229,.28); box-shadow: inset 0 1px rgba(255,255,255,.1), 0 30px 90px rgba(0,0,0,.2); }
.care-core span { color: #b6b8d4; font-size: 12px; }.care-core strong { margin: 5px 0 9px; font-size: clamp(28px, 4vw, 54px); }.care-core small { max-width: 150px; color: #9295ae; font-size: 9px; line-height: 1.5; }
.copyright { position: relative; z-index: 2; color: #777b91; }
.form-side { display: grid; place-items: center; min-height: 100dvh; padding: 36px; background: var(--canvas); }
.login-card { width: min(100%, 430px); padding: 38px; border: 1px solid var(--line); border-radius: 20px; background: var(--surface); box-shadow: var(--shadow); }
.login-card header { margin-bottom: 28px; }.login-card header span { color: var(--accent); font-size: 12px; font-weight: 700; }.login-card h2 { margin: 8px 0 6px; font-size: 30px; letter-spacing: -.04em; }.login-card header p { margin: 0; color: var(--muted); font-size: 13px; }
.captcha-row { width: 100%; display: grid; grid-template-columns: 1fr 132px; gap: 10px; }
.captcha { position: relative; height: 40px; overflow: hidden; padding: 0; border: 1px solid var(--line); border-radius: var(--radius-control); background: var(--surface-soft); cursor: pointer; }
.captcha img { width: 100%; height: 100%; object-fit: cover; }.captcha .el-icon { position: absolute; right: 5px; bottom: 5px; padding: 3px; border-radius: 50%; color: #fff; background: rgba(0,0,0,.5); }
.captcha-error { display: grid; height: 100%; place-items: center; padding-right: 20px; color: var(--muted); font-size: 11px; }
.login-button { width: 100%; height: 46px; margin-top: 8px; }
.security-note { margin: 22px 0 0; color: var(--muted); font-size: 11px; line-height: 1.6; text-align: center; }
@media (prefers-reduced-motion: no-preference) { .orbit-one { animation: rotate 26s linear infinite; }.orbit-two { animation: rotate 18s linear infinite reverse; } @keyframes rotate { to { transform: rotate(360deg); } } }
@media (max-width: 920px) { .login-page { grid-template-columns: 1fr; }.brand-side { display: none; }.form-side { padding: 18px; }.login-card { padding: 28px 22px; } }
</style>
