<script setup>
import { onMounted, ref } from 'vue'
import LoadState from '@/components/LoadState.vue'
import AppCard from '@/components/AppCard.vue'
import * as api from '@/api/activities'
import { pageList } from '@/utils/format'

const loading = ref(true)
const error = ref('')
const rows = ref([])
const active = ref('REGISTRATING')
const keyword = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = pageList(await api.getActivities({
      keyword: keyword.value.trim() || undefined,
      status: active.value || undefined,
      pageNum: 1,
      pageSize: 50
    }))
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function changeStatus(status) {
  active.value = status
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page top-safe">
      <header style="display:flex;justify-content:space-between;align-items:start">
        <div>
          <h1 class="page-title">社区活动</h1>
          <p class="page-desc">和邻里一起，丰富每一天</p>
        </div>
        <router-link to="/activities/mine">
          <van-button size="small" icon="records-o">我的活动</van-button>
        </router-link>
      </header>

      <!-- 点击搜索或键盘回车才请求，避免每输入一个字都访问后端。 -->
      <van-search
        v-model="keyword"
        shape="round"
        maxlength="50"
        show-action
        placeholder="搜索活动名称或活动地点"
        @search="load"
        @clear="load"
      >
        <template #action>
          <button class="search-action" type="button" @click="load">搜索</button>
        </template>
      </van-search>

      <div class="metric-picker">
        <button
          v-for="item in [['REGISTRATING','报名中'],['IN_PROGRESS','进行中'],['ENDED','已结束'],['','全部']]"
          :key="item[0]"
          class="metric-pill"
          :class="{ active: active === item[0] }"
          @click="changeStatus(item[0])"
        >
          {{ item[1] }}
        </button>
      </div>

      <LoadState
        :loading="loading"
        :error="error"
        :empty="!rows.length"
        empty-text="暂无相关活动"
        @retry="load"
      >
        <div style="margin-top:14px">
          <router-link
            v-for="item in rows"
            :key="item.id"
            :to="`/activities/${item.id}`"
            style="display:block;margin-bottom:12px"
          >
            <AppCard :item="item" />
          </router-link>
        </div>
      </LoadState>
    </div>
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
