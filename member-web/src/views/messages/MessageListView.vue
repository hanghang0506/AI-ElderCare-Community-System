<script setup>
import { onMounted, reactive, ref } from 'vue'
import { showSuccessToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import LoadState from '@/components/LoadState.vue'
import * as api from '@/api/messages'
import { formatDateTime, pageList, messageTypeLabel, messageTypeType, plainMessageContent } from '@/utils/format'
import { confirmAction } from '@/utils/confirm'

const loading = ref(true), error = ref(''), rows = ref([]), active = ref('')
const query = reactive({ isRead: undefined, pageNum: 1, pageSize: 30 })

async function load() {
  loading.value = true; error.value = ''
  query.isRead = active.value === '' ? undefined : Number(active.value)
  try { rows.value = pageList(await api.getMessages(query)) }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
async function markAll() {
  if (!await confirmAction({ title: '全部标为已读？', message: '当前所有未读消息都会标记为已读。' })) return
  const count = await api.readAll(); showSuccessToast(`已处理 ${count || 0} 条消息`); load()
}
onMounted(load)
</script>

<template>
  <div>
    <PageNav title="站内消息" right-text="全部已读" @right="markAll" />
    <van-tabs v-model:active="active" sticky @change="load">
      <van-tab title="全部" name="" />
      <van-tab title="未读" name="0" />
      <van-tab title="已读" name="1" />
    </van-tabs>
    <main class="sub-page">
      <LoadState :loading="loading" :error="error" :empty="!rows.length" empty-text="暂无消息" @retry="load">
        <router-link v-for="item in rows" :key="item.id" :to="`/messages/${item.id}`" class="list-card" style="display:block">
          <div style="display:flex;align-items:start;gap:11px">
            <span v-if="!item.isRead" style="flex:0 0 auto;width:10px;height:10px;margin-top:7px;border-radius:50%;background:var(--accent)" />
            <div style="min-width:0;flex:1">
              <div style="display:flex;justify-content:space-between;gap:10px"><h3 class="list-title">{{ item.title }}</h3><van-tag :type="messageTypeType(item.type)" plain>{{ messageTypeLabel(item.type) }}</van-tag></div>
              <p style="display:-webkit-box;overflow:hidden;margin:5px 0;color:var(--muted);font-size:.88rem;line-height:1.55;-webkit-line-clamp:2;-webkit-box-orient:vertical">{{ plainMessageContent(item.content) }}</p>
              <span style="color:var(--muted);font-size:.76rem">{{ formatDateTime(item.createTime) }}</span>
            </div>
          </div>
        </router-link>
      </LoadState>
    </main>
  </div>
</template>
