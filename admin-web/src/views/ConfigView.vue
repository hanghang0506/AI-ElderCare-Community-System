<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { confirmAction } from '@/utils/confirm'
import { EditPen, Refresh, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import ContentState from '@/components/ContentState.vue'
import { getConfigs, updateConfig } from '@/api/config'
import { formatDateTime } from '@/utils/format'

const loading = ref(false), error = ref(''), items = ref([]), keyword = ref('')
const dialog = ref(false), saving = ref(false), form = ref({})
const filtered = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  return key ? items.value.filter((item) => `${item.configKey} ${item.description}`.toLowerCase().includes(key)) : items.value
})

async function load() { loading.value = true; error.value = ''; try { items.value = await getConfigs() || [] } catch(e) { error.value = e.message } finally { loading.value = false } }
function edit(item) { form.value = { ...item }; dialog.value = true }
async function save() {
  if (!String(form.value.configValue ?? '').trim()) return ElMessage.warning('配置值不能为空')
  if (!await confirmAction(`确定更新配置 ${form.value.configKey} 吗？新值将立即生效。`, '更新配置', { type: 'warning' })) return
  saving.value = true
  try { await updateConfig(form.value); ElMessage.success('配置已更新，旧缓存已失效'); dialog.value = false; await load() } finally { saving.value = false }
}
function category(key='') { if (key.includes('ai.')) return ['AI 服务', 'primary']; if (key.includes('point')) return ['积分规则', 'success']; if (key.includes('token')) return ['Token', 'warning']; return ['基础配置', 'info'] }
onMounted(load)
</script>

<template>
  <div class="page-wrap">
    <PageHeader title="系统配置" description="统一管理 AI 提示词、积分规则和 Token 有效期"><el-button :icon="Refresh" @click="load">刷新</el-button></PageHeader>
    <section class="config-intro">
      <div><strong class="mono-num">{{ items.length }}</strong><span>个可管理配置项</span></div>
      <p>更新完成后，数据库值立即生效，Spring Cache 中的旧值同步删除。</p>
      <el-input v-model="keyword" clearable :prefix-icon="Search" placeholder="搜索 key 或描述" />
    </section>
    <ContentState :loading="loading" :error="error" :empty="!filtered.length" @retry="load">
      <section class="config-list surface">
        <article v-for="item in filtered" :key="item.configKey">
          <div class="key-line"><el-tag :type="category(item.configKey)[1]" effect="plain">{{ category(item.configKey)[0] }}</el-tag><code>{{ item.configKey }}</code></div>
          <div class="config-main"><div><h3>{{ item.description || '未填写描述' }}</h3><p>{{ item.configValue }}</p></div><el-button v-permission="'ADMIN'" :icon="EditPen" @click="edit(item)">编辑</el-button></div>
          <small>最后更新：{{ formatDateTime(item.updateTime) }}</small>
        </article>
      </section>
    </ContentState>
    <el-dialog v-model="dialog" title="编辑系统配置" width="560px">
      <el-form label-position="top"><el-form-item label="配置 Key"><el-input :model-value="form.configKey" disabled /></el-form-item><el-form-item label="配置说明"><el-input v-model="form.description" /></el-form-item><el-form-item label="配置值" required><el-input v-model="form.configValue" type="textarea" :rows="form.configKey?.includes('prompt') ? 8 : 3" /></el-form-item></el-form>
      <template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存并生效</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.config-intro{display:grid;grid-template-columns:auto 1fr minmax(230px,340px);align-items:center;gap:24px;margin-bottom:16px;padding:4px 2px}.config-intro>div{display:flex;align-items:baseline;gap:8px}.config-intro strong{font-size:38px}.config-intro span,.config-intro p{color:var(--muted);font-size:12px}.config-intro p{margin:0;max-width:540px;line-height:1.6}.config-list{overflow:hidden}.config-list article{padding:20px 22px;border-bottom:1px solid var(--line)}.config-list article:last-child{border-bottom:0}.key-line{display:flex;align-items:center;gap:10px}.key-line code{color:var(--accent);font-size:12px}.config-main{display:flex;align-items:center;justify-content:space-between;gap:20px}.config-main h3{margin:12px 0 6px;font-size:15px}.config-main p{max-width:900px;margin:0;color:var(--muted);font-size:13px;line-height:1.6;white-space:pre-wrap;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}article small{display:block;margin-top:10px;color:var(--muted);font-size:10px}
@media(max-width:760px){.config-intro{grid-template-columns:1fr}.config-main{align-items:flex-start}.config-main .el-button{flex:0 0 auto}}
</style>
