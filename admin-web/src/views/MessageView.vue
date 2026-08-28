<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Message, Plus, Refresh, RefreshRight } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import ContentState from '@/components/ContentState.vue'
import * as api from '@/api/messages'
import { formatDateTime, requestId, statusMeta } from '@/utils/format'

const loading = ref(false), error = ref(''), rows = ref([]), total = ref(0), activeTab = ref('tasks')
const query = reactive({ status: '', userId: '', pageNum: 1, pageSize: 10 })
const composeVisible = ref(false), sending = ref(false), sendMode = ref('single')
const form = reactive({ userId: '', userIdsText: '', allEnabledMembers: false, type: 'SYSTEM', title: '', content: '', requestId: '' })

async function load() {
  loading.value = true; error.value = ''
  try { const page = activeTab.value === 'failures' ? await api.getFailedNotifications(query) : await api.getNotificationTasks(query); rows.value = page.list || []; total.value = page.total || 0 }
  catch(e) { error.value = e.message }
  finally { loading.value = false }
}
function openCompose() { Object.assign(form, { userId: '', userIdsText: '', allEnabledMembers: false, type: 'SYSTEM', title: '', content: '', requestId: requestId('admin-message') }); sendMode.value = 'single'; composeVisible.value = true }
async function send() {
  if (!form.title.trim() || !form.content.trim()) return ElMessage.warning('请填写消息标题和内容')
  sending.value = true
  try {
    if (sendMode.value === 'single') {
      if (!form.userId) return ElMessage.warning('请填写接收会员 ID')
      await api.sendSingleMessage({ userId: Number(form.userId), type: form.type, title: form.title, content: form.content, requestId: form.requestId })
    } else {
      const userIds = form.allEnabledMembers ? null : form.userIdsText.split(/[,\s]+/).filter(Boolean).map(Number)
      if (!form.allEnabledMembers && !userIds.length) return ElMessage.warning('请填写会员 ID，或选择全部启用会员')
      await api.sendBatchMessage({ userIds, allEnabledMembers: form.allEnabledMembers, type: form.type, title: form.title, content: form.content, requestId: form.requestId })
    }
    ElMessage.success('消息任务已提交'); composeVisible.value = false; load()
  } finally { sending.value = false }
}
async function retry(row) { await api.retryNotification(row.id); ElMessage.success('已提交补偿重试'); load() }
function changeTab() { query.pageNum = 1; query.status = ''; load() }
onMounted(load)
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="消息通知" description="单发、批量推送并跟踪通知投递结果"><el-button :icon="Refresh" @click="load">刷新</el-button><el-button v-permission="'ADMIN'" type="primary" :icon="Plus" @click="openCompose">新建消息</el-button></PageHeader>
    <section class="surface panel">
      <div class="task-tabs"><el-segmented v-model="activeTab" :options="[{label:'全部任务',value:'tasks'},{label:'失败补偿',value:'failures'}]" @change="changeTab"/><div class="spacer"/><el-input v-model="query.userId" clearable placeholder="会员 ID" style="width:150px" @keyup.enter="load"/><el-select v-if="activeTab==='tasks'" v-model="query.status" clearable placeholder="投递状态" style="width:150px" @change="load"><el-option v-for="s in ['PENDING','PROCESSING','SUCCESS','FAILED']" :key="s" :label="statusMeta(s)[0]" :value="s"/></el-select></div>
    </section>
    <section class="surface table-panel">
      <ContentState :loading="loading" :error="error" :empty="!rows.length" empty-text="暂无通知任务" @retry="load">
        <el-table :data="rows" stripe>
          <el-table-column prop="id" label="任务 ID" width="90" />
          <el-table-column label="接收会员" width="110"><template #default="{row}">#{{row.userId}}</template></el-table-column>
          <el-table-column label="消息" min-width="240"><template #default="{row}"><div class="message-cell"><b>{{row.title}}</b><span>{{row.type}} / {{row.bizType}}</span></div></template></el-table-column>
          <el-table-column label="状态" width="100"><template #default="{row}"><el-tag class="status-tag" :type="statusMeta(row.status)[1]">{{statusMeta(row.status)[0]}}</el-tag></template></el-table-column>
          <el-table-column prop="retryCount" label="重试次数" width="90" />
          <el-table-column label="失败原因" min-width="180" show-overflow-tooltip><template #default="{row}">{{row.lastError||'-'}}</template></el-table-column>
          <el-table-column label="创建时间" width="155"><template #default="{row}">{{formatDateTime(row.createTime)}}</template></el-table-column>
          <el-table-column label="操作" width="100" fixed="right"><template #default="{row}"><el-button v-if="row.status==='FAILED'" v-permission="'ADMIN'" text type="primary" :icon="RefreshRight" @click="retry(row)">重试</el-button><span v-else class="muted">-</span></template></el-table-column>
        </el-table>
        <div class="pagination"><el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" layout="total, prev, pager, next" @change="load"/></div>
      </ContentState>
    </section>

    <el-dialog v-model="composeVisible" title="新建站内消息" width="620px">
      <el-form label-position="top">
        <el-form-item label="发送方式"><el-radio-group v-model="sendMode"><el-radio-button value="single">单个会员</el-radio-button><el-radio-button value="batch">批量发送</el-radio-button></el-radio-group></el-form-item>
        <el-form-item v-if="sendMode==='single'" label="接收会员 ID" required><el-input-number v-model="form.userId" :min="1" controls-position="right" style="width:100%"/></el-form-item>
        <template v-else><el-form-item><el-checkbox v-model="form.allEnabledMembers">发送给全部已启用会员</el-checkbox></el-form-item><el-form-item v-if="!form.allEnabledMembers" label="会员 ID 列表" required><el-input v-model="form.userIdsText" placeholder="使用逗号或空格分隔，例如：2, 3, 5" /></el-form-item></template>
        <el-form-item label="消息类型"><el-select v-model="form.type" style="width:100%"><el-option label="系统通知" value="SYSTEM"/><el-option label="预约通知" value="APPOINTMENT"/><el-option label="活动通知" value="ACTIVITY"/><el-option label="健康提醒" value="HEALTH_REMINDER"/></el-select></el-form-item>
        <el-form-item label="消息标题" required><el-input v-model="form.title" maxlength="200" show-word-limit /></el-form-item>
        <el-form-item label="消息内容" required><el-input v-model="form.content" type="textarea" :rows="6" maxlength="5000" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="composeVisible=false">取消</el-button><el-button type="primary" :icon="Message" :loading="sending" @click="send">提交发送</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.task-tabs{display:flex;align-items:center;gap:10px;flex-wrap:wrap}.task-tabs .spacer{flex:1}.table-panel{margin-top:16px;overflow:hidden}.message-cell{display:grid;gap:5px}.message-cell span{color:var(--muted);font-size:10px}.pagination{display:flex;justify-content:flex-end;padding:18px}@media(max-width:640px){.task-tabs .spacer{display:none}.task-tabs{align-items:stretch;flex-direction:column}.task-tabs .el-input,.task-tabs .el-select{width:100%!important}}
</style>
