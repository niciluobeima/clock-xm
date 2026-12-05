<template>
  <div>
    <el-row :gutter="16">
      <!-- 卡片一：文字广播 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>📢 文字广播</template>
          <el-form label-position="top">
            <el-form-item label="目标设备（逗号分隔，留空=全部）">
              <el-input v-model="deviceIds" placeholder="CLK-SZ-LCD-000001,CLK-SZ-LED-000002" />
            </el-form-item>
            <el-form-item label="广播内容">
              <el-input v-model="content" type="textarea" :rows="3" placeholder="如：请到操场集合" />
            </el-form-item>
            <el-form-item label="内容字号">
              <el-radio-group v-model="noticeFontSize">
                <el-radio-button :value="48">小</el-radio-button>
                <el-radio-button :value="64">中</el-radio-button>
                <el-radio-button :value="80">大</el-radio-button>
                <el-radio-button :value="96">超大</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-form>
          <el-button type="primary" @click="sendNotice">发送广播</el-button>
          <el-button type="danger" @click="stopNotice">停止广播</el-button>
        </el-card>
      </el-col>

      <!-- 卡片二：倒计时 -->
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>⏳ 倒计时</template>
          <el-form label-position="top">
            <el-form-item label="目标设备（逗号分隔，留空=全部）">
              <el-input v-model="countdownDeviceIds" placeholder="CLK-SZ-LCD-000001,CLK-SZ-LED-000002" />
            </el-form-item>
            <el-form-item label="倒计时标题">
              <el-input v-model="countdownTitle" placeholder="可选，如：距离考试结束" />
            </el-form-item>
            <el-form-item label="标题字号">
              <el-radio-group v-model="countdownTitleSize">
                <el-radio-button :value="20">小</el-radio-button>
                <el-radio-button :value="28">中</el-radio-button>
                <el-radio-button :value="36">大</el-radio-button>
                <el-radio-button :value="44">超大</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="倒计时方式">
              <el-radio-group v-model="countdownMode">
                <el-radio-button value="duration">按时长</el-radio-button>
                <el-radio-button value="time">按时间点</el-radio-button>
              </el-radio-group>
            </el-form-item>

            <template v-if="countdownMode === 'duration'">
              <el-form-item label="快捷时长">
                <div class="dur-btns">
                  <el-button
                    v-for="d in quickDurations" :key="d.min"
                    :type="countdownMinutes === d.min ? 'primary' : 'default'"
                    @click="countdownMinutes = d.min">{{ d.label }}</el-button>
                </div>
              </el-form-item>
              <el-form-item label="自定义时长（分钟）">
                <el-input-number v-model="countdownMinutes" :min="1" :max="1440" :step="1" />
                <span class="dur-hint">发送即开始倒计时，到点自动结束</span>
              </el-form-item>
            </template>

            <template v-else>
              <el-form-item label="目标时间">
                <el-date-picker
                  v-model="countdownTarget"
                  type="datetime"
                  placeholder="选择目标时间"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  style="width: 100%" />
              </el-form-item>
            </template>
          </el-form>
          <el-button type="primary" @click="sendCountdown">发送倒计时</el-button>
          <el-button type="danger" @click="stopCountdown">停止倒计时</el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-top:16px">
      <template #header>设备当前显示状态（每 10 秒刷新）</template>
      <el-table :data="statusList" border stripe size="small">
        <el-table-column prop="deviceName" label="设备" min-width="140">
          <template #default="{ row }">
            {{ row.deviceName || row.deviceId }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="modeTag(row.displayMode)" size="small">{{ modeText(row.displayMode) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="displayContent" label="内容" min-width="220">
          <template #default="{ row }">
            <span :style="{ color: row.displayContent ? '#374151' : '#c0c4cc' }">{{ row.displayContent || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="在线" width="80">
          <template #default="{ row }">
            <span :style="{ color: row.online ? '#67c23a' : '#c0c4cc' }">{{ row.online ? '在线' : '离线' }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, watchEffect, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { broadcastApi, deviceApi } from '@/api/clock'

// ===== 文字广播 =====
const deviceIds = ref('')
const content = ref('')
const noticeFontSize = ref(64)   // 广播内容字号(px)

// ===== 倒计时 =====
const countdownDeviceIds = ref('')
const countdownTitle = ref('')
const countdownTitleSize = ref(28) // 倒计时标题字号(px)
const countdownMode = ref('duration')
const countdownMinutes = ref(30)
const countdownTarget = ref('')
const quickDurations = [
  { min: 5, label: '5分钟' },
  { min: 15, label: '15分钟' },
  { min: 30, label: '30分钟' },
  { min: 60, label: '1小时' },
  { min: 120, label: '2小时' }
]

// ===== 表单数据保留：刷新页面后自动回填（存浏览器本地） =====
const FORM_KEY = 'cc_broadcast_form'

function loadSavedForm() {
  try {
    const s = JSON.parse(localStorage.getItem(FORM_KEY) || '{}')
    deviceIds.value = s.deviceIds || ''
    content.value = s.content || ''
    noticeFontSize.value = s.noticeFontSize || 64
    countdownDeviceIds.value = s.countdownDeviceIds || ''
    countdownTitle.value = s.countdownTitle || ''
    countdownTitleSize.value = s.countdownTitleSize || 28
    countdownMode.value = s.countdownMode || 'duration'
    countdownMinutes.value = s.countdownMinutes || 30
    countdownTarget.value = s.countdownTarget || ''
  } catch (e) { /* 忽略 */ }
}

function saveForm() {
  try {
    localStorage.setItem(FORM_KEY, JSON.stringify({
      deviceIds: deviceIds.value,
      content: content.value,
      noticeFontSize: noticeFontSize.value,
      countdownDeviceIds: countdownDeviceIds.value,
      countdownTitle: countdownTitle.value,
      countdownTitleSize: countdownTitleSize.value,
      countdownMode: countdownMode.value,
      countdownMinutes: countdownMinutes.value,
      countdownTarget: countdownTarget.value
    }))
  } catch (e) { /* 忽略 */ }
}

// ===== 设备当前显示状态 =====
const statusList = ref([])
let statusTimer = null

async function loadStatus() {
  const r = await deviceApi.list()
  if (r.code === 0) {
    statusList.value = (r.data || []).filter(d => d.online)
  }
}

function modeText(m) {
  return { template: '正常模板', notice: '广播中', countdown: '倒计时中' }[m] || '正常模板'
}
function modeTag(m) {
  return { template: 'info', notice: 'warning', countdown: 'danger' }[m] || 'info'
}

onMounted(() => {
  loadSavedForm()
  loadStatus()
  statusTimer = setInterval(loadStatus, 10000)
})
onBeforeUnmount(() => {
  if (statusTimer) clearInterval(statusTimer)
})

// 表单任何字段变化即自动保存，刷新页面数据不丢
watchEffect(saveForm)

function parseIds(s) {
  return s.split(',').map(x => x.trim()).filter(Boolean)
}

function pad2(n) { return String(n).padStart(2, '0') }
function formatDateTime(d) {
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
}

// ===== 文字广播操作 =====
async function sendNotice() {
  if (!content.value.trim()) return ElMessage.warning('请输入广播内容')
  const r = await broadcastApi.send({ deviceIds: parseIds(deviceIds.value), content: content.value.trim(), fontSize: noticeFontSize.value })
  r.code === 0 ? ElMessage.success('已广播到 ' + r.data.count + ' 台设备') : ElMessage.error('失败：' + r.message)
}

async function stopNotice() {
  try {
    await ElMessageBox.confirm('确认停止广播？只停止广播，倒计时不受影响。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await broadcastApi.stop({ deviceIds: parseIds(deviceIds.value) })
  r.code === 0 ? ElMessage.success('已停止广播（' + r.data.count + ' 台设备）') : ElMessage.error('失败：' + r.message)
}

// ===== 倒计时操作 =====
async function sendCountdown() {
  let targetTime
  if (countdownMode.value === 'duration') {
    // 按时长：目标时间 = 当前时间 + 时长（分钟）
    targetTime = formatDateTime(new Date(Date.now() + countdownMinutes.value * 60000))
  } else {
    if (!countdownTarget.value) return ElMessage.warning('请选择倒计时目标时间')
    targetTime = countdownTarget.value
  }
  const r = await broadcastApi.countdown({ deviceIds: parseIds(countdownDeviceIds.value), targetTime, title: countdownTitle.value.trim(), titleFontSize: countdownTitleSize.value })
  r.code === 0 ? ElMessage.success('已发送倒计时到 ' + r.data.count + ' 台设备') : ElMessage.error('失败：' + r.message)
}

async function stopCountdown() {
  try {
    await ElMessageBox.confirm('确认停止倒计时？只停止倒计时，广播不受影响。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await broadcastApi.stopCountdown({ deviceIds: parseIds(countdownDeviceIds.value) })
  r.code === 0 ? ElMessage.success('已停止倒计时（' + r.data.count + ' 台设备）') : ElMessage.error('失败：' + r.message)
}
</script>

<style scoped>
.dur-btns { display: flex; flex-wrap: wrap; gap: 8px; }
.dur-btns .el-button { margin: 0; }
.dur-hint { margin-left: 12px; color: #94a3b8; font-size: 12px; }
</style>
