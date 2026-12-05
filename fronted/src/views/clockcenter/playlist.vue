<template>
  <div class="pl-page">
    <div class="pl-header">
      <div>
        <div class="pl-title">节目单</div>
        <div class="pl-sub">按星期和时段自动切换模板，到点设备自动换内容，无需人工操作</div>
      </div>
      <el-button type="primary" @click="openCreate">+ 新建节目单</el-button>
    </div>

    <el-card v-if="playlists.length === 0" shadow="never" class="pl-empty">
      还没有节目单。点「新建节目单」给设备排一张自动轮播计划，例如：早上显示欢迎语、上课显示课表时钟、午休显示提醒、放学显示通知。
    </el-card>

    <el-card v-for="p in playlists" :key="p.playlistId" shadow="never" class="pl-card">
      <div class="pl-card-head">
        <div class="pl-card-title">
          <span class="pl-name">{{ p.name }}</span>
          <el-tag size="small" :type="p.enabled ? 'success' : 'info'" class="pl-tag">
            {{ p.enabled ? '轮播中' : '已停用' }}
          </el-tag>
        </div>
        <div class="pl-card-ops">
          <el-switch :model-value="p.enabled" @change="v => togglePlaylist(p, v)" style="margin-right:14px" />
          <el-button size="small" @click="openEdit(p)">编辑</el-button>
          <el-button size="small" type="danger" plain @click="removePlaylist(p)">删除</el-button>
        </div>
      </div>
      <div class="pl-meta">
        设备：<span class="pl-dev">{{ deviceName(p.deviceId) }}</span>
        <span class="pl-sep">·</span>
        节目 {{ p.items.length }} 段
        <span v-if="p.lastTemplateId" class="pl-sep">·</span>
        <span v-if="p.lastTemplateId">当前播放：<span class="pl-cur">{{ templateName(p.lastTemplateId) }}</span></span>
      </div>
      <div v-if="p.items.length" class="pl-items">
        <div v-for="it in p.items" :key="it.itemId" class="pl-item">
          <span class="pl-dow">{{ DOW[it.dayOfWeek] }}</span>
          <span class="pl-time">{{ it.startTime }} ~ {{ it.endTime }}</span>
          <span class="pl-tpl">{{ templateName(it.templateId) }}</span>
        </div>
      </div>
    </el-card>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editorOpen" :title="editorMode === 'create' ? '新建节目单' : '编辑节目单'" width="760px" top="5vh">
      <el-form label-width="90px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" placeholder="如：一号教室日常" style="width:280px" />
        </el-form-item>
        <el-form-item label="绑定设备" required>
          <el-select v-model="form.deviceId" placeholder="选择设备" style="width:280px">
            <el-option v-for="d in devices" :key="d.deviceId" :label="d.deviceName + '（' + d.deviceId + '）'" :value="d.deviceId" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否启用">
          <el-switch v-model="form.enabled" />
          <span class="pl-form-tip">停用后保留设置，但不再自动切换</span>
        </el-form-item>
      </el-form>

      <div class="pl-editor">
        <div class="pl-editor-tip">
          为每天添加节目时段。同一天可以排多段；留空的日子不切换；跨天时段（如 22:00~06:30）自动支持。
        </div>
        <div v-for="day in 7" :key="day" class="pl-day">
          <div class="pl-day-head">
            <span class="pl-day-name">{{ DOW[day] }}</span>
            <el-button size="small" text type="primary" @click="addItem(day)">+ 添加时段</el-button>
          </div>
          <div v-for="(it, idx) in itemsOf(day)" :key="idx" class="pl-day-row">
            <el-time-picker v-model="it.startTime" format="HH:mm" value-format="HH:mm" placeholder="开始" style="width:110px" />
            <span class="pl-tilde">~</span>
            <el-time-picker v-model="it.endTime" format="HH:mm" value-format="HH:mm" placeholder="结束" style="width:110px" />
            <el-select v-model="it.templateId" placeholder="选择模板" style="flex:1;margin-left:8px">
              <el-option v-for="t in templates" :key="t.templateId" :label="t.templateName" :value="t.templateId" />
            </el-select>
            <el-button size="small" type="danger" text @click="removeItem(day, idx)">删除</el-button>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="editorOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePlaylist">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { playlistApi, deviceApi, templateApi } from '@/api/clock'

const DOW = { 1: '周一', 2: '周二', 3: '周三', 4: '周四', 5: '周五', 6: '周六', 7: '周日' }

const playlists = ref([])
const devices = ref([])
const templates = ref([])

const editorOpen = ref(false)
const editorMode = ref('create')
const saving = ref(false)
const editingId = ref('')
const form = ref({ name: '', deviceId: '', enabled: true })
const dayItems = ref([]) // 7 个数组，下标 0 表示周一

async function load() {
  const [pr, dr, tr] = await Promise.all([playlistApi.list(), deviceApi.list(), templateApi.list()])
  playlists.value = pr.code === 0 ? (pr.data || []) : []
  devices.value = dr.code === 0 ? (dr.data || []) : []
  templates.value = tr.code === 0 ? (tr.data || []) : []
}

function deviceName(id) {
  const d = devices.value.find(x => x.deviceId === id)
  return d ? (d.deviceName || id) : id
}
function templateName(id) {
  const t = templates.value.find(x => x.templateId === id)
  return t ? t.templateName : (id || '—')
}

function itemsOf(day) {
  return dayItems.value[day - 1] || []
}

function openCreate() {
  editorMode.value = 'create'
  editingId.value = ''
  form.value = { name: '', deviceId: '', enabled: true }
  dayItems.value = Array.from({ length: 7 }, () => [])
  editorOpen.value = true
}

function openEdit(p) {
  editorMode.value = 'edit'
  editingId.value = p.playlistId
  form.value = { name: p.name, deviceId: p.deviceId, enabled: !!p.enabled }
  const arr = Array.from({ length: 7 }, () => [])
  ;(p.items || []).forEach(it => {
    if (it.dayOfWeek >= 1 && it.dayOfWeek <= 7) {
      arr[it.dayOfWeek - 1].push({ templateId: it.templateId, startTime: it.startTime, endTime: it.endTime })
    }
  })
  dayItems.value = arr
  editorOpen.value = true
}

function addItem(day) {
  dayItems.value[day - 1].push({ templateId: '', startTime: '', endTime: '' })
}

function removeItem(day, idx) {
  dayItems.value[day - 1].splice(idx, 1)
}

function collectItems() {
  const items = []
  dayItems.value.forEach((arr, i) => {
    arr.forEach(it => {
      if (it.templateId && it.startTime && it.endTime) {
        items.push({ templateId: it.templateId, dayOfWeek: i + 1, startTime: it.startTime, endTime: it.endTime })
      }
    })
  })
  return items
}

async function savePlaylist() {
  if (!form.value.name || !form.value.name.trim()) return ElMessage.warning('请填写名称')
  if (!form.value.deviceId) return ElMessage.warning('请选择设备')
  const items = collectItems()
  if (items.length === 0) return ElMessage.warning('请至少添加一个节目时段')
  saving.value = true
  try {
    const body = { name: form.value.name.trim(), deviceId: form.value.deviceId, enabled: form.value.enabled, items }
    const r = editorMode.value === 'create'
      ? await playlistApi.create(body)
      : await playlistApi.update(editingId.value, body)
    r.code === 0 ? (ElMessage.success('已保存'), editorOpen.value = false, load()) : ElMessage.error('保存失败：' + r.message)
  } finally {
    saving.value = false
  }
}

async function togglePlaylist(p, enabled) {
  const r = await playlistApi.toggle(p.playlistId, enabled)
  r.code === 0 ? (p.enabled = enabled, ElMessage.success(enabled ? '已启用轮播' : '已停用轮播')) : ElMessage.error('操作失败：' + r.message)
}

async function removePlaylist(p) {
  try {
    await ElMessageBox.confirm('删除节目单「' + p.name + '」？删除后不再自动切换。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await playlistApi.remove(p.playlistId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('删除失败：' + r.message)
}

onMounted(load)
</script>

<style scoped>
.pl-page { padding: 16px 20px 60px; min-height: calc(100vh - 100px); }
.pl-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.pl-title { font-size: 20px; font-weight: 600; color: #1f2937; }
.pl-sub { font-size: 13px; color: #6b7280; margin-top: 4px; }
.pl-empty { padding: 40px; text-align: center; color: #9ca3af; font-size: 13px; }
.pl-card { margin-bottom: 14px; }
.pl-card-head { display: flex; justify-content: space-between; align-items: center; }
.pl-card-title { display: flex; align-items: center; gap: 10px; }
.pl-name { font-size: 15px; font-weight: 600; color: #1f2937; }
.pl-tag { margin-left: 4px; }
.pl-meta { font-size: 13px; color: #6b7280; margin: 8px 0 10px; }
.pl-dev { color: #374151; font-weight: 500; }
.pl-cur { color: #2563eb; font-weight: 500; }
.pl-sep { margin: 0 8px; color: #d1d5db; }
.pl-items { display: flex; flex-wrap: wrap; gap: 8px; }
.pl-item {
  display: inline-flex; align-items: center; gap: 8px;
  background: #f5f7fa; border: 1px solid #eef0f3; border-radius: 8px;
  padding: 5px 12px; font-size: 12.5px; color: #374151;
}
.pl-dow { font-weight: 600; color: #2563eb; }
.pl-time { font-family: Consolas, monospace; color: #6b7280; }
.pl-tpl { color: #1f2937; }
.pl-form-tip { margin-left: 10px; font-size: 12px; color: #9ca3af; }
.pl-editor { margin-top: 6px; border-top: 1px solid #f0f0f0; padding-top: 12px; max-height: 46vh; overflow-y: auto; }
.pl-editor-tip { font-size: 12px; color: #9ca3af; margin-bottom: 10px; }
.pl-day { margin-bottom: 10px; }
.pl-day-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.pl-day-name { font-size: 13px; font-weight: 600; color: #374151; }
.pl-day-row { display: flex; align-items: center; margin-bottom: 6px; }
.pl-tilde { margin: 0 8px; color: #9ca3af; }
</style>
