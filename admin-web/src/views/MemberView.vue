<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Search, View } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import ContentState from '@/components/ContentState.vue'
import * as api from '@/api/members'
import { formatDate, formatDateTime, levelLabel, requestId, statusMeta } from '@/utils/format'
import { confirmAction } from '@/utils/confirm'

const loading = ref(false), error = ref(''), rows = ref([]), total = ref(0)
const query = reactive({ phone: '', realName: '', status: '', memberLevel: '', pageNum: 1, pageSize: 10 })
const detailVisible = ref(false), detailLoading = ref(false), detail = ref(null)
const levelVisible = ref(false), levelForm = reactive({ id: null, memberLevel: '' })
const pointsVisible = ref(false), pointsForm = reactive({ id: null, changeAmount: 100, reason: '', requestId: '' })
const passwordVisible = ref(false), passwordForm = reactive({ id: null, newPassword: '' })

async function load() {
  loading.value = true; error.value = ''
  try { const page = await api.getMembers(query); rows.value = page.list || []; total.value = page.total || 0 }
  catch (e) { error.value = e.message }
  finally { loading.value = false }
}
function resetQuery() { Object.assign(query, { phone: '', realName: '', status: '', memberLevel: '', pageNum: 1 }); load() }
async function showDetail(id) { detailVisible.value = true; detailLoading.value = true; try { detail.value = await api.getMemberDetail(id) } finally { detailLoading.value = false } }
async function toggleStatus(row) {
  const next = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  if (!await confirmAction(`确定${next === 'DISABLED' ? '禁用' : '启用'}会员「${row.realName || row.phone}」吗？`, '会员状态确认', { type: next === 'DISABLED' ? 'warning' : 'info', confirmButtonText: '确认操作' })) return
  await api.updateMemberStatus(row.id, next); ElMessage.success('会员状态已更新'); load()
}
function openLevel(row) { Object.assign(levelForm, { id: row.id, memberLevel: row.memberLevel }); levelVisible.value = true }
async function saveLevel() { await api.updateMemberLevel(levelForm.id, levelForm.memberLevel); ElMessage.success('会员等级已更新'); levelVisible.value = false; load() }
function openPoints(row) { Object.assign(pointsForm, { id: row.id, changeAmount: 100, reason: '', requestId: requestId('admin-points') }); pointsVisible.value = true }
async function savePoints() { if (!pointsForm.reason.trim()) return ElMessage.warning('请填写积分调整原因'); await api.adjustMemberPoints(pointsForm.id, pointsForm); ElMessage.success('积分调整成功'); pointsVisible.value = false; load() }
function openPassword(row) { Object.assign(passwordForm, { id: row.id, newPassword: '' }); passwordVisible.value = true }
function handleMore(command, row) {
  if (command === 'level') openLevel(row)
  else if (command === 'points') openPoints(row)
  else if (command === 'status') toggleStatus(row)
  else if (command === 'password') openPassword(row)
}
async function savePassword() { if (passwordForm.newPassword.length < 6) return ElMessage.warning('新密码至少 6 位'); if (!await confirmAction('重置后该会员的旧 Token 将失效，确定继续吗？', '重置密码', { type: 'warning' })) return; await api.resetMemberPassword(passwordForm.id, passwordForm.newPassword); ElMessage.success('密码重置成功'); passwordVisible.value = false }
onMounted(load)
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="会员管理" description="查看会员档案、业务摘要与账号状态"><el-button :icon="Refresh" @click="load">刷新</el-button></PageHeader>
    <section class="surface panel filters">
      <el-input v-model="query.phone" clearable placeholder="手机号" :prefix-icon="Search" @keyup.enter="query.pageNum=1;load()" />
      <el-input v-model="query.realName" clearable placeholder="真实姓名" @keyup.enter="query.pageNum=1;load()" />
      <el-select v-model="query.status" clearable placeholder="账号状态"><el-option label="启用" value="ENABLED"/><el-option label="禁用" value="DISABLED"/></el-select>
      <el-select v-model="query.memberLevel" clearable placeholder="会员等级"><el-option v-for="v in ['NORMAL','SILVER','GOLD','PLATINUM','DIAMOND']" :key="v" :label="levelLabel(v)" :value="v"/></el-select>
      <el-button type="primary" @click="query.pageNum=1;load()">查询</el-button><el-button @click="resetQuery">重置</el-button>
    </section>
    <section class="surface table-panel">
      <ContentState :loading="loading" :error="error" :empty="!rows.length" empty-text="没有找到会员" @retry="load">
        <el-table :data="rows" stripe>
          <el-table-column prop="id" label="ID" width="68" />
          <el-table-column label="会员" min-width="170"><template #default="{row}"><div class="member-cell"><el-avatar :size="36">{{ (row.realName || row.phone).slice(-2) }}</el-avatar><div><b>{{ row.realName || '未设置姓名' }}</b><span>{{ row.phone }}</span></div></div></template></el-table-column>
          <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip />
          <el-table-column label="等级" width="82"><template #default="{row}">{{ levelLabel(row.memberLevel) }}</template></el-table-column>
          <el-table-column label="积分" width="82"><template #default="{row}"><b class="mono-num">{{ row.points }}</b></template></el-table-column>
          <el-table-column label="状态" width="82"><template #default="{row}"><el-tag class="status-tag" :type="statusMeta(row.status)[1]">{{ statusMeta(row.status)[0] }}</el-tag></template></el-table-column>
          <el-table-column label="注册时间" width="126"><template #default="{row}">{{ formatDate(row.createTime) }}</template></el-table-column>
          <el-table-column label="操作" width="170" fixed="right"><template #default="{row}"><div class="table-actions"><el-button text type="primary" :icon="View" @click="showDetail(row.id)">详情</el-button><el-dropdown @command="cmd => handleMore(cmd, row)"><el-button text>更多</el-button><template #dropdown><el-dropdown-menu><el-dropdown-item command="level">调整等级</el-dropdown-item><el-dropdown-item command="points">调整积分</el-dropdown-item><el-dropdown-item command="status" divided>{{row.status==='ENABLED'?'禁用账号':'启用账号'}}</el-dropdown-item><el-dropdown-item command="password">重置密码</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div></template></el-table-column>
        </el-table>
        <div class="pagination"><el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next" @change="load" /></div>
      </ContentState>
    </section>

    <el-drawer v-model="detailVisible" title="会员档案" size="min(520px, 92vw)">
      <ContentState :loading="detailLoading"><template v-if="detail"><div class="profile-head"><el-avatar :size="62" :src="detail.avatar?.url">{{(detail.realName||detail.phone).slice(-2)}}</el-avatar><div><h2>{{detail.realName||'未设置姓名'}}</h2><p>{{detail.phone}} · {{levelLabel(detail.memberLevel)}}</p></div></div><el-descriptions :column="2" border><el-descriptions-item label="邮箱" :span="2">{{detail.email||'-'}}</el-descriptions-item><el-descriptions-item label="性别">{{detail.gender||'-'}}</el-descriptions-item><el-descriptions-item label="出生日期">{{formatDate(detail.birthDate)}}</el-descriptions-item><el-descriptions-item label="身高">{{detail.height?detail.height+' cm':'-'}}</el-descriptions-item><el-descriptions-item label="紧急联系人">{{detail.emergencyContact||'-'}}</el-descriptions-item><el-descriptions-item label="积分">{{detail.points}}</el-descriptions-item><el-descriptions-item label="注册时间">{{formatDateTime(detail.createTime)}}</el-descriptions-item></el-descriptions><div class="summary-grid"><div><span>健康记录</span><strong>{{detail.health?.recordCount??0}}</strong></div><div><span>累计预约</span><strong>{{detail.appointments?.totalCount??0}}</strong></div><div><span>已完成</span><strong>{{detail.appointments?.completedCount??0}}</strong></div></div></template></ContentState>
    </el-drawer>
    <el-dialog v-model="levelVisible" title="调整会员等级" width="420px"><el-form label-position="top"><el-form-item label="新等级"><el-select v-model="levelForm.memberLevel" style="width:100%"><el-option v-for="v in ['NORMAL','SILVER','GOLD','PLATINUM','DIAMOND']" :key="v" :label="levelLabel(v)" :value="v"/></el-select></el-form-item></el-form><template #footer><el-button @click="levelVisible=false">取消</el-button><el-button type="primary" @click="saveLevel">保存</el-button></template></el-dialog>
    <el-dialog v-model="pointsVisible" title="手动调整积分" width="460px"><el-form label-position="top"><el-form-item label="变动数量"><el-input-number v-model="pointsForm.changeAmount" :min="-999999" :max="999999" style="width:100%"/><small class="muted">正数增加，负数扣减</small></el-form-item><el-form-item label="业务原因" required><el-input v-model="pointsForm.reason" type="textarea" :rows="3" maxlength="255" show-word-limit /></el-form-item></el-form><template #footer><el-button @click="pointsVisible=false">取消</el-button><el-button type="primary" @click="savePoints">确认调整</el-button></template></el-dialog>
    <el-dialog v-model="passwordVisible" title="重置会员密码" width="440px"><el-form label-position="top"><el-form-item label="新密码"><el-input v-model="passwordForm.newPassword" type="password" show-password maxlength="32" /><small class="muted">长度 6-32 位，保存后旧 Token 立即失效</small></el-form-item></el-form><template #footer><el-button @click="passwordVisible=false">取消</el-button><el-button type="primary" @click="savePassword">确认重置</el-button></template></el-dialog>
  </div>
</template>

<style scoped>
.filters{display:grid;grid-template-columns:repeat(4,minmax(130px,1fr)) auto auto;gap:10px;margin-bottom:16px}.table-panel{overflow:hidden}.member-cell{display:flex;align-items:center;gap:10px}.member-cell div{display:grid;gap:3px}.member-cell b{font-size:13px}.member-cell span{color:var(--muted);font-size:11px}.pagination{display:flex;justify-content:flex-end;padding:18px}.profile-head{display:flex;align-items:center;gap:16px;margin-bottom:24px}.profile-head h2{margin:0 0 5px}.profile-head p{margin:0;color:var(--muted)}.summary-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-top:18px}.summary-grid div{display:grid;gap:8px;padding:16px;border-radius:12px;background:var(--surface-soft)}.summary-grid span{color:var(--muted);font-size:11px}.summary-grid strong{font-size:24px}.el-form-item small{display:block;margin-top:6px}
@media(max-width:1000px){.filters{grid-template-columns:1fr 1fr auto auto}}@media(max-width:650px){.filters{grid-template-columns:1fr 1fr}.filters .el-button{margin:0}.summary-grid{grid-template-columns:1fr}}
</style>
