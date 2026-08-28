<script setup>
import { onMounted, ref } from 'vue'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import AppCard from '@/components/AppCard.vue'
import * as api from '@/api/appointments'

const loading = ref(true)
const error = ref('')
const rows = ref([])
const keyword = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await api.getPackages({
      keyword: keyword.value.trim() || undefined
    }) || []
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <PageNav title="体检套餐" right-text="我的预约" @right="$router.push('/appointments')" />
    <main class="sub-page">
      <section class="hero" style="margin-bottom:16px">
        <span>社区健康体检</span>
        <strong>早发现，早安心</strong>
        <p>使用积分预约适合自己的体检套餐</p>
      </section>

      <van-search
        v-model="keyword"
        shape="round"
        maxlength="50"
        show-action
        placeholder="搜索套餐名称或适用人群"
        @search="load"
        @clear="load"
      >
        <template #action>
          <button class="search-action" type="button" @click="load">搜索</button>
        </template>
      </van-search>

      <LoadState
        :loading="loading"
        :error="error"
        :empty="!rows.length"
        empty-text="暂无可预约套餐"
        @retry="load"
      >
        <router-link
          v-for="item in rows"
          :key="item.id"
          :to="`/packages/${item.id}`"
          style="display:block;margin-bottom:12px"
        >
          <AppCard :item="item" kind="package" />
        </router-link>
      </LoadState>
    </main>
  </div>
</template>

<style scoped>
.search-action {
  min-width: 52px;
  min-height: 48px;
  border: 0;
  background: transparent;
  color: var(--van-primary-color);
  font-size: 16px;
  font-weight: 700;
}
</style>
