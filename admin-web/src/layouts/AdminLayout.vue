<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import {
  Bell, Calendar, DataAnalysis, DocumentChecked, Expand, FirstAidKit, Fold,
  Menu as MenuIcon, Moon, Setting, Sunny, Tickets, User,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const app = useAppStore()
const iconMap = { Bell, Calendar, DataAnalysis, DocumentChecked, FirstAidKit, Setting, Tickets, User }

const menuItems = computed(() => router.getRoutes()
  .filter((item) => item.meta?.icon && (!item.meta.role || item.meta.role === auth.user?.role))
  .sort((a, b) => ['dashboard','members','messages','activities','packages','appointments','questionnaires','config'].indexOf(a.name) - ['dashboard','members','messages','activities','packages','appointments','questionnaires','config'].indexOf(b.name)))

const menuGroups = computed(() => {
  const byName = Object.fromEntries(menuItems.value.map((item) => [item.name, item]))
  return [
    { label: '工作台', names: ['dashboard'] },
    { label: '社区运营', names: ['members', 'messages', 'activities'] },
    { label: '健康服务', names: ['packages', 'appointments', 'questionnaires'] },
    { label: '系统', names: ['config'] },
  ].map((group) => ({ ...group, items: group.names.map((name) => byName[name]).filter(Boolean) }))
    .filter((group) => group.items.length)
})

async function logout() {
  await auth.signOut()
  router.replace('/login')
}
</script>

<template>
  <div class="admin-shell" :class="{ collapsed: app.collapsed }">
    <aside class="sidebar">
      <div class="brand" @click="router.push('/dashboard')">
        <div class="brand-mark">领</div>
        <div class="brand-copy"><b>颐养云</b><span>ELDERCARE OPS</span></div>
      </div>

      <nav aria-label="主导航">
        <section v-for="group in menuGroups" :key="group.label" class="nav-group">
          <p>{{ group.label }}</p>
          <router-link v-for="item in group.items" :key="item.name" :to="{ name: item.name }" :title="item.meta.title">
            <el-icon><component :is="iconMap[item.meta.icon]" /></el-icon>
            <span>{{ item.meta.title }}</span>
          </router-link>
        </section>
      </nav>

      <div class="sidebar-foot">
        <div class="identity">
          <el-avatar :size="34">{{ auth.user?.phone?.slice(-2) }}</el-avatar>
          <div><b>系统管理员</b><span>{{ auth.user?.phone }}</span></div>
        </div>
      </div>
    </aside>

    <div v-if="app.mobileMenu" class="mobile-mask" @click="app.mobileMenu = false" />
    <aside v-if="app.mobileMenu" class="mobile-drawer">
      <div class="mobile-drawer-head"><b>颐养云管理中心</b><el-button text @click="app.mobileMenu = false"><el-icon><Fold /></el-icon></el-button></div>
      <template v-for="group in menuGroups" :key="group.label">
        <span class="mobile-group-label">{{ group.label }}</span>
        <router-link v-for="item in group.items" :key="item.name" :to="{ name: item.name }" @click="app.mobileMenu = false">
          <el-icon><component :is="iconMap[item.meta.icon]" /></el-icon>{{ item.meta.title }}
        </router-link>
      </template>
    </aside>

    <main class="main-column">
      <header class="topbar">
        <div class="topbar-left">
          <el-button class="desktop-collapse" circle text @click="app.toggleSidebar"><el-icon><Expand v-if="app.collapsed" /><Fold v-else /></el-icon></el-button>
          <el-button class="mobile-trigger" circle text @click="app.mobileMenu = true"><el-icon><MenuIcon /></el-icon></el-button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>管理中心</el-breadcrumb-item>
            <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="top-actions">
          <el-tooltip :content="app.theme === 'light' ? '切换深色模式' : '切换浅色模式'">
            <el-button circle text @click="app.toggleTheme"><el-icon><Moon v-if="app.theme === 'light'" /><Sunny v-else /></el-icon></el-button>
          </el-tooltip>
          <el-tooltip content="通知任务"><el-button circle text @click="router.push('/messages')"><el-icon><Bell /></el-icon></el-button></el-tooltip>
          <el-dropdown @command="(cmd) => cmd === 'logout' && logout()">
            <button class="profile-button"><el-avatar :size="32">{{ auth.user?.phone?.slice(-2) }}</el-avatar><span>{{ auth.user?.phone }}</span></button>
            <template #dropdown><el-dropdown-menu><el-dropdown-item command="logout">退出登录</el-dropdown-item></el-dropdown-menu></template>
          </el-dropdown>
        </div>
      </header>
      <section class="content"><router-view /></section>
    </main>
  </div>
</template>

<style scoped>
.admin-shell { min-height: 100dvh; display: grid; grid-template-columns: 248px minmax(0, 1fr); transition: grid-template-columns .25s cubic-bezier(.16,1,.3,1); }
.admin-shell.collapsed { grid-template-columns: 82px minmax(0, 1fr); }
.sidebar { position: sticky; top: 0; height: 100dvh; display: flex; flex-direction: column; padding: 20px 14px; border-right: 1px solid var(--line); background: var(--sidebar); color: var(--ink); overflow: hidden; }
.brand { height: 48px; display: flex; align-items: center; gap: 12px; padding: 0 8px; cursor: pointer; white-space: nowrap; }
.brand-mark { width: 38px; height: 38px; flex: 0 0 auto; display: grid; place-items: center; border-radius: 11px; color: #fff; background: linear-gradient(145deg, #6d6de5, #4848bd); box-shadow: 0 8px 20px rgba(91,91,214,.25); font-weight: 900; }
.brand-copy { display: grid; gap: 3px; opacity: 1; transition: opacity .15s; }
.brand-copy b { font-size: 17px; letter-spacing: .08em; }
.brand-copy span { color: var(--sidebar-muted); font: 9px/1 "Segoe UI", sans-serif; letter-spacing: .16em; }
nav { display: grid; gap: 18px; margin-top: 30px; }
.nav-group { display: grid; gap: 4px; }
.nav-group p { margin: 0 12px 6px; color: #a0a5b1; font-size: 10px; font-weight: 700; letter-spacing: .12em; }
nav a { min-height: 42px; display: flex; align-items: center; gap: 12px; padding: 0 12px; border-radius: 10px; color: var(--sidebar-muted); font-size: 13px; font-weight: 600; white-space: nowrap; transition: background .18s, color .18s, transform .18s; }
nav a:hover { color: var(--ink); background: var(--surface-soft); transform: translateX(2px); }
nav a.router-link-active { color: var(--accent); background: var(--accent-soft); }
nav .el-icon { flex: 0 0 auto; font-size: 18px; }
.collapsed .brand-copy, .collapsed nav a span, .collapsed .identity div, .collapsed .nav-group p { opacity: 0; pointer-events: none; }
.collapsed nav a { justify-content: center; padding: 0; }
.sidebar-foot { margin-top: auto; padding-top: 14px; border-top: 1px solid var(--line); }
.identity { display: flex; align-items: center; gap: 10px; padding: 9px; border-radius: 11px; background: var(--surface-soft); white-space: nowrap; }
.identity div { display: grid; gap: 3px; transition: opacity .15s; }
.identity b { font-size: 12px; }.identity span { color: var(--sidebar-muted); font-size: 10px; }
.main-column { min-width: 0; }
.topbar { height: 68px; position: sticky; top: 0; z-index: 20; display: flex; align-items: center; justify-content: space-between; padding: 0 28px; background: color-mix(in srgb, var(--surface) 88%, transparent); border-bottom: 1px solid var(--line); backdrop-filter: blur(16px); }
.topbar-left, .top-actions { display: flex; align-items: center; gap: 10px; }
.profile-button { min-height: 40px; display: flex; align-items: center; gap: 9px; padding: 4px 8px 4px 4px; border: 1px solid transparent; border-radius: 22px; color: var(--ink); background: transparent; cursor: pointer; }
.profile-button:hover { border-color: var(--line); background: var(--surface-soft); }
.profile-button span { font-size: 12px; font-weight: 600; }
.content { padding: 28px; }
.mobile-trigger, .mobile-drawer, .mobile-mask { display: none; }
@media (max-width: 900px) {
  .admin-shell, .admin-shell.collapsed { display: block; }.sidebar { display: none; }.desktop-collapse { display: none; }.mobile-trigger { display: inline-flex; }
  .content { padding: 20px 16px; }.topbar { padding: 0 14px; }.profile-button span { display: none; }
  .mobile-mask { display: block; position: fixed; inset: 0; z-index: 49; background: rgba(3,15,14,.48); backdrop-filter: blur(3px); }
  .mobile-drawer { display: flex; position: fixed; inset: 0 auto 0 0; z-index: 50; width: min(82vw, 300px); flex-direction: column; gap: 6px; padding: 16px; background: var(--sidebar); color: var(--ink); box-shadow: 20px 0 50px rgba(0,0,0,.2); }
  .mobile-drawer-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
  .mobile-drawer a { display: flex; align-items: center; gap: 12px; min-height: 46px; padding: 0 14px; border-radius: 11px; color: var(--sidebar-muted); }
  .mobile-group-label { margin: 14px 14px 3px; color: #a0a5b1; font-size: 10px; font-weight: 700; letter-spacing: .12em; }
  .mobile-drawer a.router-link-active { background: var(--accent-soft); color: var(--accent); }
}
</style>
