<template>
  <div>
    <el-card shadow="never" class="cc-card">
      <template #header>切换模板下发</template>
      <el-form :inline="true">
        <el-form-item label="目标设备">
          <el-select v-model="cmd.deviceId" placeholder="选择设备" style="width: 220px">
            <el-option v-for="d in devices" :key="d.deviceId" :label="d.deviceName + '（' + d.deviceId + '）'" :value="d.deviceId" />
          </el-select>
        </el-form-item>
        <el-form-item label="选择模板">
          <el-select v-model="cmd.templateId" placeholder="选择模板" style="width: 220px">
            <el-option v-for="t in templates" :key="t.templateId" :label="t.templateName" :value="t.templateId" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="hasNotice" label="通知标题">
          <el-input v-model="cmd.noticeTitle" style="width: 180px" />
        </el-form-item>
        <el-form-item v-if="hasNotice" label="通知内容">
          <el-input v-model="cmd.noticeContent" style="width: 220px" />
        </el-form-item>
      </el-form>
      <div v-if="selectedTemplate" class="cc-preview">
        <div class="cc-preview-head">模板预览</div>
        <div class="cc-preview-box"><PreviewBox :layout-json="effectiveLayout" /></div>
      </div>
      <div style="margin-top: 12px">
        <el-button type="primary" @click="create">下发命令</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>命令列表</span>
          <el-button size="small" type="danger" @click="removeAll">全部删除</el-button>
        </div>
      </template>
      <el-table :data="commands" border stripe>
        <el-table-column prop="commandId" label="编号" width="160" />
        <el-table-column prop="deviceId" label="设备" width="170" />
        <el-table-column label="动作" width="110">
          <template #default="{ row }">{{ ACTION_LABELS[row.action] || row.action }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="STATUS_TYPES[row.status] || 'info'">{{ STATUS_LABELS[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="回执信息" min-width="220">
          <template #default="{ row }">
            <span :title="row.ackMessage" style="word-break:break-all">{{ row.ackMessage || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { commandApi, deviceApi, templateApi } from '@/api/clock'
import PreviewBox from './components/PreviewBox.vue'

// 动作中文名（用于命令列表展示，兼容历史命令）
const ACTION_LABELS = { switch_template: '切换模板', set_brightness: '调亮度', set_time: '校时', power_on: '开机', power_off: '休眠', reboot: '重启', send_notice: '发通知', stop_notice: '停止通知', set_countdown: '倒计时', stop_countdown: '停止倒计时', screenshot: '截图', open_settings: '打开设置', shell: '远程命令' }
const STATUS_LABELS = { pending: '待下发', delivered: '已下发', acked: '已回执', timeout: '超时', failed: '失败' }
const STATUS_TYPES = { pending: 'warning', delivered: 'primary', acked: 'success', timeout: 'danger', failed: 'danger' }

const devices = ref([])
const templates = ref([])
const commands = ref([])
const cmd = ref({ deviceId: '', templateId: '', noticeTitle: '', noticeContent: '' })

const CMD_KEY = 'cc_command_form'
let refreshTimer = null

// 恢复上次的选择（切换页面后回来不丢）
function restoreCmd() {
  try {
    const saved = localStorage.getItem(CMD_KEY)
    if (saved) cmd.value = { ...cmd.value, ...JSON.parse(saved) }
  } catch (e) { /* 忽略 */ }
}

// 选择变化时保存
watch(cmd, (v) => {
  try { localStorage.setItem(CMD_KEY, JSON.stringify(v)) } catch (e) { /* 忽略 */ }
}, { deep: true })

const hasNotice = computed(() => {
  const t = templates.value.find(x => x.templateId === cmd.value.templateId)
  if (!t) return false
  try {
    const widgets = JSON.parse(t.layoutJson).widgets || []
    return widgets.some(w => w.type === 'notice')
  } catch { return false }
})

function formatTime(v) {
  if (!v) return ''
  try { return new Date(String(v).replace(' ', 'T')).toLocaleString() } catch { return v }
}

async function loadSelects() {
  const [dr, tr] = await Promise.all([deviceApi.list(), templateApi.list()])
  devices.value = dr.code === 0 ? (dr.data || []) : []
  templates.value = tr.code === 0 ? (tr.data || []) : []
}

async function load() {
  const r = await commandApi.list()
  commands.value = r.code === 0 ? (r.data || []) : []
}

function applyNoticeToLayout(layoutJson, title, content) {
  try {
    const obj = JSON.parse(layoutJson)
    ;(obj.widgets || []).forEach(w => {
      if (w.type === 'notice') {
        w.props = w.props || {}
        w.props.title = title
        w.props.content = content
      }
    })
    return JSON.stringify(obj)
  } catch { return layoutJson }
}

// 当前选中的模板 + 应用通知后的最终布局（PreviewBox 按比例缩放渲染）
const selectedTemplate = computed(() => templates.value.find(x => x.templateId === cmd.value.templateId))
const effectiveLayout = computed(() => {
  if (!selectedTemplate.value) return '{}'
  let layout = selectedTemplate.value.layoutJson
  if (hasNotice.value) {
    layout = applyNoticeToLayout(layout, cmd.value.noticeTitle, cmd.value.noticeContent)
  }
  return layout
})

async function create() {
  if (!cmd.value.deviceId) return ElMessage.warning('请先选择设备')
  if (!cmd.value.templateId) return ElMessage.warning('请先选择模板')
  const params = { templateId: cmd.value.templateId }
  if (hasNotice.value) {
    params.noticeTitle = cmd.value.noticeTitle
    params.noticeContent = cmd.value.noticeContent
  }
  const r = await commandApi.create({ deviceId: cmd.value.deviceId, action: 'switch_template', params, timeoutSeconds: 30 })
  r.code === 0 ? (ElMessage.success('已下发 ' + r.data.commandId), load()) : ElMessage.error('下发失败：' + r.message)
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除命令 ' + row.commandId + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await commandApi.remove(row.commandId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('删除失败：' + r.message)
}

async function removeAll() {
  try {
    await ElMessageBox.confirm('确认删除所有命令？此操作不可恢复！', '警告', { type: 'warning' })
  } catch (e) { return }
  const r = await commandApi.removeAll()
  r.code === 0 ? (ElMessage.success('已删除全部命令'), load()) : ElMessage.error('删除失败：' + r.message)
}

onMounted(() => {
  restoreCmd()
  loadSelects()
  load()
  refreshTimer = setInterval(load, 2000)
})

onBeforeUnmount(() => {
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
.cc-preview { margin-top: 12px; }
.cc-preview-head { font-size: 12px; color: #94a3b8; padding: 8px 12px; border-bottom: 1px solid #1f2937; }
.cc-preview-box { background: #000; border: 8px solid #1f2937; border-radius: 10px; overflow: hidden; }
</style>
