<template>
  <div class="ctrl-page">
    <!-- 页头 -->
    <div class="ctrl-header">
      <div class="ctrl-title">控制中心</div>
      <div class="ctrl-sub">统一管理设备控制与配置任务</div>
    </div>

    <div class="ctrl-body">
      <!-- 左侧分组导航 -->
      <aside class="ctrl-side">
        <div v-for="g in groups" :key="g.key" class="ctrl-group">
          <div class="ctrl-group-title">{{ g.label }}</div>
          <div
            v-for="it in g.items" :key="it.key"
            class="ctrl-nav" :class="{ active: it.key === activeKey, disabled: it.soon }"
            @click="selectKey(it)">
            <span class="ico">{{ it.icon }}</span>
            <span class="lbl">{{ it.label }}</span>
            <span v-if="it.soon" class="badge-soon">即将上线</span>
          </div>
        </div>
      </aside>

      <!-- 右侧内容 -->
      <section class="ctrl-main">
        <!-- 功能头部 -->
        <div class="feature-head">
          <div class="fh-ico" :style="{ background: active.color }">{{ active.icon }}</div>
          <div class="fh-text">
            <div class="fh-title">{{ active.label }}</div>
            <div class="fh-desc">{{ active.desc }}</div>
          </div>
        </div>

        <!-- 参数设置卡片 -->
        <div class="ctrl-card">
          <div class="card-title">参数设置</div>

          <!-- 亮度调节 -->
          <template v-if="activeKey === 'set_brightness'">
            <div v-if="brightnessHint" class="param-hint">{{ brightnessHint }}</div>
            <div class="param-row">
              <el-slider
                v-model="brightnessLevel"
                :min="0" :max="100" :step="1"
                style="flex:1;margin:0 24px" />
              <div class="num-input">{{ brightnessLevel }} %</div>
            </div>
            <div class="param-tip">拖动滑块或直接输入数值，范围 0~100</div>
          </template>

          <!-- 开机 / 休眠 / 重启 -->
          <template v-else-if="['power_on','power_off','reboot'].includes(activeKey)">
            <div class="param-tip">{{ actionDesc }}</div>
          </template>

          <!-- 校时 -->
          <template v-else-if="activeKey === 'set_time'">
            <div class="param-tip">点击执行后，所选设备的时间将同步为平台服务器时间</div>
          </template>

          <!-- 定时开关机 -->
          <template v-else-if="activeKey === 'power_schedule'">
            <template v-if="selectedDevices.length === 0">
              <div class="empty">暂未选择设备，请通过下方设备列表的「+ 选择设备」添加目标设备</div>
            </template>
            <template v-else>
              <div class="sched-divider">
                <span>为已选 {{ selectedDevices.length }} 台设备设置开关机时间</span>
              </div>
              <div v-for="d in scheduleDays" :key="d.day" class="sched-row">
                <span class="sched-day">{{ d.label }}</span>
                <el-time-picker v-model="d.on" placeholder="开机时间" format="HH:mm" value-format="HH:mm" clearable style="width:140px" />
                <el-time-picker v-model="d.off" placeholder="休眠时间" format="HH:mm" value-format="HH:mm" clearable style="width:140px" />
              </div>
              <div class="param-tip">留空 = 当天不自动执行；保存后将把同一份时间应用到下方设备列表中的所有设备</div>
              <div class="param-row" style="margin-top:10px">
                <button class="btn btn-primary" @click="saveSchedule">保存设置（{{ selectedDevices.length }} 台）</button>
              </div>
            </template>
          </template>

          <!-- 其它未实现功能 -->
          <template v-else>
            <div class="coming-soon">
              <div class="cs-big">{{ active.icon }}</div>
              <div class="cs-title">{{ active.label }}即将上线</div>
              <div class="muted">对应指令暂未提供后端通道</div>
            </div>
          </template>
        </div>

        <!-- 设备列表卡片 -->
        <div class="ctrl-card">
          <div class="card-head">
            <div class="card-title" style="margin:0">设备列表</div>
            <div class="card-actions">
              <button class="btn btn-primary" @click="openPicker">+ 选择设备</button>
              <button class="btn-text-danger" @click="clearList">清空列表</button>
            </div>
          </div>

          <div v-if="selectedDevices.length === 0" class="empty">
            暂未选择设备，请通过「+ 选择设备」添加目标
          </div>
          <div v-else class="dev-list">
            <div v-for="(d, i) in selectedDevices" :key="d.deviceId" class="dev-item">
              <div class="idx">{{ pad(i + 1) }}</div>
              <div class="dev-info">
                <div class="dev-name">{{ d.deviceName || d.deviceId }}</div>
                <div class="dev-sub">{{ d.deviceId }} · <span class="muted">{{ d._status }}</span></div>
              </div>
              <div class="dev-tag">{{ d._tag }}</div>
              <button class="btn-icon" @click="removeDev(d.deviceId)" title="移除">🗑</button>
            </div>
          </div>
        </div>
      </section>
    </div>

    <!-- 右下角悬浮执行按钮 -->
    <button v-if="canExec && selectedDevices.length" class="fab" @click="execute">
      <span class="play">▶</span>
      <span>执行</span>
      <span class="badge">{{ selectedDevices.length }}</span>
    </button>

    <!-- 设备选择弹窗 -->
    <el-dialog v-model="pickerOpen" title="选择设备" width="680px" top="6vh">
      <div style="display:flex;gap:8px;margin-bottom:12px">
        <el-input v-model="pickerKw" placeholder="搜索设备ID / 名称" clearable style="flex:1"/>
        <el-select v-model="pickerGroup" placeholder="按组快速选择" clearable style="width:190px" @change="onPickGroup">
          <el-option v-for="g in deviceGroups" :key="g.groupId" :label="g.groupName + '（' + (g.deviceCount || 0) + '台）'" :value="g.groupId" />
        </el-select>
      </div>
      <el-table
        ref="pickerTableEl"
        class="picker-table"
        :data="filteredPicker"
        height="380"
        row-key="deviceId"
        @selection-change="onPickerSel"
        @row-click="onPickerRowClick">
        <el-table-column type="selection" width="48"/>
        <el-table-column prop="deviceId" label="设备ID" min-width="180"/>
        <el-table-column prop="deviceName" label="名称" min-width="120"/>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.online ? 'success' : (row.status === 1 ? 'info' : 'warning')" size="small">
              {{ statusOf(row) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <span class="picker-tip">已选 {{ pickerSelected.length }} 台</span>
        <el-button @click="pickerOpen = false">取消</el-button>
        <el-button type="primary" @click="confirmPicker">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { commandApi, deviceApi, groupApi } from '@/api/clock'

// ===== 左侧分组（显示 / 运维）=====
const groups = [
  {
    key: 'display', label: '显示', items: [
      { key: 'set_brightness',  icon: '☀',  label: '亮度调节',   desc: '统一调整设备亮度，适用于不同环境光场景', color: '#fef3c7', action: 'set_brightness' },
      { key: 'set_time',        icon: '🕐',  label: '校时',       desc: '设备联网对时，同步到互联网标准北京时间', color: '#fce7f3', action: 'set_time' }
    ]
  },
  {
    key: 'ops', label: '运维', items: [
      { key: 'reboot',           icon: '↻', label: '重启',       desc: '远程重启设备系统',       color: '#fee2e2', action: 'reboot' },
      { key: 'power_on',         icon: '⏻', label: '开机',       desc: '唤醒设备恢复显示',       color: '#dcfce7', action: 'power_on' },
      { key: 'power_off',        icon: '⏼', label: '休眠',       desc: '关闭屏幕进入休眠（黑屏）',   color: '#fee2e2', action: 'power_off' },
      { key: 'open_settings',    icon: '⚙', label: '打开设置',   desc: '在设备上打开安卓系统设置页', color: '#dbeafe', action: 'open_settings' },
      { key: 'open_config',      icon: '☰', label: '进入配置页', desc: '在设备上打开接入配置页，可切换离线/在线模式', color: '#fef3c7', action: 'open_config' },
      { key: 'power_schedule',   icon: '⏰', label: '定时开关机', desc: '按星期几设置设备自动开关机时间', color: '#dbeafe', action: null }
    ]
  }
]

const activeKey = ref('set_brightness')

const active = computed(() => {
  for (const g of groups) for (const it of g.items) if (it.key === activeKey.value) return it
  return groups[0].items[0]
})

const canExec = computed(() => !!active.value.action)

function selectKey(it) {
  if (it.soon) {
    ElMessage.info(it.label + ' 即将上线')
    return
  }
  activeKey.value = it.key
  if (it.key === 'power_schedule') loadScheduleForSelection()
  if (it.key === 'set_brightness') loadBrightnessForSelection()
}

// ===== 参数 =====
const brightnessLevel = ref(50)
const brightnessHint = ref('')
let onlineTimer = null

// 进入亮度调节或选中设备后：用选中设备当前亮度回填滑块，供用户参考后再决定调不调
function loadBrightnessForSelection() {
  const devs = selectedDevices.value
  if (!devs.length) return
  // 从最新设备列表取各设备亮度（而非选中时的快照）
  const vals = devs.map(d => {
    const fresh = allDevices.value.find(x => x.deviceId === d.deviceId)
    const b = fresh ? fresh.brightness : d.brightness
    return b
  }).filter(b => b != null)
  if (!vals.length) return
  const allSame = vals.every(b => b === vals[0])
  if (allSame) {
    // 亮度一致：直接回填，无提示
    brightnessLevel.value = vals[0]
    brightnessHint.value = ''
  } else {
    // 亮度不一致：不回填（避免误导），提示范围
    brightnessHint.value = '已选 ' + devs.length + ' 台设备亮度各不相同（' + Math.min(...vals) + '%~' + Math.max(...vals) + '%），统一设置将覆盖所有设备'
  }
}

// ===== 定时开关机 =====
const scheduleDays = ref([])

function initScheduleDays() {
  const labels = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  scheduleDays.value = labels.map((l, i) => ({ day: i + 1, label: l, on: '', off: '' }))
}

// 进入定时开关机时：若下方已选设备，加载第一台的现有设置作为起点（批量设置时统一覆盖）
function loadScheduleForSelection() {
  initScheduleDays()
  const firstDev = selectedDevices.value[0]
  if (!firstDev) return
  deviceApi.getPowerSchedule(firstDev.deviceId).then(r => {
    if (r.code === 0 && r.data) {
      r.data.forEach(item => {
        const d = scheduleDays.value.find(x => x.day === item.dayOfWeek)
        if (d) {
          d.on = item.powerOnTime || ''
          d.off = item.powerOffTime || ''
        }
      })
    }
  })
}

async function saveSchedule() {
  const devs = selectedDevices.value
  if (devs.length === 0) return ElMessage.warning('请先通过「+ 选择设备」添加目标设备')
  const schedules = scheduleDays.value.map(d => ({
    dayOfWeek: d.day,
    powerOnTime: d.on || '',
    powerOffTime: d.off || ''
  }))
  let ok = 0
  for (const dev of devs) {
    const r = await deviceApi.savePowerSchedule(dev.deviceId, { schedules })
    if (r.code === 0) {
      ok++
      const d = allDevices.value.find(x => x.deviceId === dev.deviceId)
      if (d) d.scheduleSummary = summaryOf(schedules)
    }
  }
  ok === devs.length
    ? ElMessage.success('已保存 ' + devs.length + ' 台设备的定时开关机设置')
    : ElMessage.warning('部分设备保存失败（成功 ' + ok + '/' + devs.length + ' 台）')
}

// 生成本地摘要（与后端规则一致，用于保存后立即更新列表显示）
function summaryOf(schedules) {
  const setDays = schedules.filter(s => s.powerOnTime || s.powerOffTime)
  if (setDays.length === 0) return '未设置'
  const first = setDays[0]
  const sameAll = setDays.length === 7 && schedules.every(s => s.powerOnTime === first.powerOnTime && s.powerOffTime === first.powerOffTime)
  if (sameAll) return first.powerOffTime ? ('每天 ' + first.powerOnTime + '-' + first.powerOffTime) : ('每天 ' + first.powerOnTime + ' 开机')
  const weekdays = setDays.length === 5 && setDays.every(s => s.dayOfWeek <= 5 && s.powerOnTime === first.powerOnTime && s.powerOffTime === first.powerOffTime)
  if (weekdays) return first.powerOffTime ? ('周一至周五 ' + first.powerOnTime + '-' + first.powerOffTime) : ('周一至周五 ' + first.powerOnTime + ' 开机')
  return '已设置 ' + setDays.length + ' 天'
}

const actionDesc = computed(() => {
  const m = {
    power_on: '开机指令会唤醒设备恢复显示',
    power_off: '休眠会让设备黑屏进入省电状态，设备保持在线可随时唤醒',
    reboot: '重启指令会重启设备系统，预计 30~60s 后恢复在线'
  }
  return m[activeKey.value] || ''
})

// ===== 设备选择 =====
const allDevices = ref([])
const selectedDevices = ref([])
const pickerOpen = ref(false)
const pickerKw = ref('')
const pickerSelected = ref([])
const pickerTableEl = ref(null)
const deviceGroups = ref([])
const pickerGroup = ref('')

async function loadGroups() {
  const r = await groupApi.list()
  deviceGroups.value = r.code === 0 ? (r.data || []) : []
}

// 按组快速选择：清空搜索，勾选组内全部设备
function onPickGroup(groupId) {
  pickerGroup.value = groupId || ''
  pickerKw.value = ''
  nextTick(() => {
    if (!pickerTableEl.value) return
    filteredPicker.value.forEach(row => pickerTableEl.value.toggleRowSelection(row, false))
    if (!groupId) return
    filteredPicker.value.filter(d => d.groupId === groupId)
      .forEach(row => pickerTableEl.value.toggleRowSelection(row, true))
  })
}

async function loadDevices() {
  const r = await deviceApi.list()
  if (r.code === 0) {
    allDevices.value = (r.data || []).map(d => ({ ...d }))
    syncSelectedStatus()
  }
}

// 设备状态文案：在线 / 离线(曾上线) / 未连接(从未上报) / 已停用
function statusOf(d) {
  if (d.online) return '在线'
  if (d.status !== 1) return '已停用'
  return d.lastHeartbeat ? '离线' : '未连接'
}

// 用最新设备列表刷新已选设备的在线/离线状态
function syncSelectedStatus() {
  if (!selectedDevices.value.length) return
  const map = {}
  allDevices.value.forEach(d => { map[d.deviceId] = d })
  selectedDevices.value = selectedDevices.value.map(d => {
    const f = map[d.deviceId]
    if (f) {
      return {
        ...d,
        online: f.online,
        status: f.status,
        lastHeartbeat: f.lastHeartbeat,
        _status: statusOf(f)
      }
    }
    return d
  })
}

// 设备在线状态同步：定时拉取设备列表，刷新在线/离线状态
async function syncOnline() {
  const r = await deviceApi.list()
  if (r.code !== 0) return
  allDevices.value = (r.data || []).map(d => ({ ...d }))
  syncSelectedStatus()
}

const filteredPicker = computed(() => {
  const kw = pickerKw.value.trim().toLowerCase()
  if (!kw) return allDevices.value
  return allDevices.value.filter(d =>
    (d.deviceId || '').toLowerCase().includes(kw) ||
    (d.deviceName || '').toLowerCase().includes(kw))
})

function openPicker() {
  pickerSelected.value = [...selectedDevices.value]
  pickerOpen.value = true
  nextTick(() => {
    if (!pickerTableEl.value) return
    filteredPicker.value.forEach(row => {
      if (selectedDevices.value.some(s => s.deviceId === row.deviceId)) {
        pickerTableEl.value.toggleRowSelection(row, true)
      }
    })
  })
}

function onPickerSel(rows) {
  pickerSelected.value = rows
}

// 点击整行即可切换选中（不必点小复选框）；点复选框列本身时不重复处理
function onPickerRowClick(row, column) {
  if (column && column.type === 'selection') return
  pickerTableEl.value.toggleRowSelection(row)
}

function confirmPicker() {
  selectedDevices.value = pickerSelected.value.map(d => ({
    ...d,
    _status: statusOf(d),
    _tag: 'SP-' + (d.deviceId || '').slice(-2).toUpperCase()
  }))
  pickerOpen.value = false
  // 正在亮度调节页时，选中设备后回填其当前亮度
  if (activeKey.value === 'set_brightness') loadBrightnessForSelection()
}

function clearList() {
  if (selectedDevices.value.length === 0) return
  selectedDevices.value = []
  if (activeKey.value === 'set_brightness') {
    brightnessHint.value = ''
    brightnessLevel.value = 50
  }
}

function removeDev(id) {
  selectedDevices.value = selectedDevices.value.filter(d => d.deviceId !== id)
  if (activeKey.value === 'set_brightness') loadBrightnessForSelection()
}

function pad(n) { return n < 10 ? '0' + n : '' + n }

// ===== 执行 =====
async function execute() {
  if (!selectedDevices.value.length) return ElMessage.warning('请先选择设备')
  if (!canExec.value) return ElMessage.warning('当前动作不支持在控制中心直接下发')

  const action = active.value.action
  if (action === 'power_off' || action === 'reboot') {
    try {
      await ElMessageBox.confirm(
        `确认对 ${selectedDevices.value.length} 台设备执行「${active.value.label}」？`,
        '提示', { type: 'warning', confirmButtonText: '确认执行', cancelButtonText: '取消' })
    } catch (e) { return }
  }

  // 组装参数
  const params = {}
  if (activeKey.value === 'set_brightness') {
    params.level = brightnessLevel.value
    params.mode = 'manual'
  }

  // 标记「下发中」
  selectedDevices.value.forEach(d => { d._status = '下发中…' })

  const ok = [], fail = []
  for (const d of selectedDevices.value) {
    try {
      const r = await commandApi.create({
        deviceId: d.deviceId,
        action,
        params,
        timeoutSeconds: 30
      })
      if (r.code === 0) ok.push(d.deviceId)
      else fail.push(d.deviceId + '（' + (r.message || '失败') + '）')
    } catch (e) {
      fail.push(d.deviceId + '（异常）')
    }
  }

  selectedDevices.value.forEach(d => {
    if (ok.includes(d.deviceId)) d._status = '已下发 · 待设备响应'
    if (fail.some(x => x.startsWith(d.deviceId))) d._status = '下发失败'
  })

  if (ok.length) ElMessage.success(`已下发 ${ok.length} 台`)
  if (fail.length) ElMessage.error(`失败 ${fail.length} 台：\n${fail.join('\n')}`)
}

onMounted(() => {
  loadDevices()
  loadGroups()
  onlineTimer = setInterval(syncOnline, 10000)
})
onBeforeUnmount(() => {
  if (onlineTimer) clearInterval(onlineTimer)
})
</script>

<style scoped>
.ctrl-page {
  padding: 16px 20px 80px;
  background: #f5f7fa;
  min-height: calc(100vh - 100px);
}
.ctrl-header { margin-bottom: 16px; padding: 4px 4px 0; }
.ctrl-title { font-size: 20px; font-weight: 600; color: #1f2937; }
.ctrl-sub { font-size: 13px; color: #6b7280; margin-top: 4px; }

.ctrl-body { display: flex; gap: 16px; align-items: flex-start; }

/* 左侧导航 */
.ctrl-side {
  width: 210px;
  background: #fff;
  border-radius: 12px;
  padding: 10px 8px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  position: sticky;
  top: 16px;
}
.ctrl-group { margin-bottom: 14px; }
.ctrl-group:last-child { margin-bottom: 0; }
.ctrl-group-title {
  font-size: 12px;
  color: #9ca3af;
  padding: 4px 12px 6px;
  letter-spacing: 0.5px;
}
.ctrl-nav {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13.5px;
  color: #374151;
  transition: all 0.15s;
  position: relative;
}
.ctrl-nav:hover { background: #f3f4f6; }
.ctrl-nav.active {
  background: linear-gradient(135deg, #eef2ff, #ede9fe);
  color: #6366f1;
  font-weight: 500;
}
.ctrl-nav.active .ico { color: #6366f1; }
.ctrl-nav.disabled { opacity: 0.55; cursor: not-allowed; }
.ctrl-nav .ico {
  width: 20px; text-align: center; font-size: 14px;
}
.badge-soon {
  margin-left: auto;
  font-size: 10px;
  padding: 2px 6px;
  background: #fef3c7;
  color: #b45309;
  border-radius: 999px;
  font-weight: 500;
}

/* 右侧内容 */
.ctrl-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}
.feature-head {
  background: #fff;
  border-radius: 12px;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}
.fh-ico {
  width: 46px; height: 46px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
}
.fh-title { font-size: 16px; font-weight: 600; color: #1f2937; }
.fh-desc { font-size: 13px; color: #6b7280; margin-top: 2px; }

/* 通用卡片 */
.ctrl-card {
  background: #fff;
  border-radius: 12px;
  padding: 16px 20px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}
.card-title {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 14px;
  color: #1f2937;
}
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
.card-actions { display: flex; gap: 10px; align-items: center; }

/* 按钮 */
.btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 14px;
  border-radius: 6px;
  font-size: 13px;
  border: 1px solid #d1d5db;
  background: #fff;
  cursor: pointer;
  color: #374151;
  transition: all 0.15s;
}
.btn:hover { border-color: #6366f1; color: #6366f1; }
.btn-primary {
  background: #6366f1;
  border-color: #6366f1;
  color: #fff;
}
.btn-primary:hover {
  background: #4f46e5;
  color: #fff;
  border-color: #4f46e5;
}
.btn-ghost {
  border-style: dashed;
  color: #6b7280;
}
.btn-ghost:hover { border-style: solid; }
.btn-text-danger {
  background: transparent;
  border: none;
  color: #ef4444;
  font-size: 13px;
  cursor: pointer;
  padding: 4px 6px;
}
.btn-text-danger:hover { text-decoration: underline; }
.btn-icon {
  background: transparent;
  border: none;
  color: #9ca3af;
  cursor: pointer;
  font-size: 14px;
  padding: 4px;
}
.btn-icon:hover { color: #ef4444; }

/* 参数设置 */
.param-row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 8px;
}
.num-input {
  width: 80px;
  text-align: center;
  padding: 6px 10px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  font-weight: 600;
  color: #1f2937;
}
.param-tip { font-size: 12px; color: #9ca3af; margin-top: 6px; }
.param-hint {
  font-size: 12px; color: #b45309; background: #fef3c7;
  padding: 6px 10px; border-radius: 6px; margin-bottom: 10px; line-height: 1.5;
}

/* Coming soon */
.coming-soon {
  text-align: center;
  padding: 36px 0;
  color: #6b7280;
}
.cs-big { font-size: 38px; margin-bottom: 10px; }
.cs-title { font-size: 14px; color: #4b5563; font-weight: 500; }
.muted { color: #9ca3af; font-size: 12px; margin-top: 4px; }

/* 设备列表 */
.empty {
  padding: 30px 0;
  text-align: center;
  color: #9ca3af;
  font-size: 13px;
  background: #fafafa;
  border-radius: 8px;
  border: 1px dashed #e5e7eb;
}
.dev-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.dev-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid #f3f4f6;
  border-radius: 10px;
  background: #fafafa;
  transition: all 0.15s;
}
.dev-item:hover { border-color: #e5e7eb; background: #fff; }
.idx {
  font-size: 12px;
  color: #9ca3af;
  width: 30px;
  font-weight: 500;
}
.dev-info { flex: 1; min-width: 0; }
.dev-name {
  font-size: 14px;
  color: #1f2937;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.dev-sub { font-size: 12px; color: #6b7280; margin-top: 2px; }
.dev-tag {
  font-size: 12px;
  padding: 2px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #4b5563;
  font-weight: 500;
}

/* 浮动执行按钮 */
.fab {
  position: fixed;
  right: 30px;
  bottom: 30px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: #1f2937;
  color: #fff;
  border: none;
  border-radius: 999px;
  padding: 10px 18px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.18);
  z-index: 100;
  transition: all 0.15s;
}
.fab:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(0, 0, 0, 0.22); }
.fab .play {
  width: 22px; height: 22px; border-radius: 50%;
  background: #6366f1; color: #fff;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 10px; padding-left: 2px;
}
.fab .badge {
  background: #ef4444;
  color: #fff;
  font-size: 11px;
  border-radius: 999px;
  padding: 2px 7px;
  margin-left: 2px;
  font-weight: 600;
}

/* 弹窗 */
.picker-tip { color: #6b7280; font-size: 13px; margin-right: 8px; }
.picker-table { user-select: none; -webkit-user-select: none; }
.picker-table :deep(.el-table__cell) { user-select: none; -webkit-user-select: none; }

/* 定时开关机 */
.sched-divider {
  display: flex; align-items: center; gap: 10px;
  margin: 14px 0 10px; font-size: 13px; font-weight: 600; color: #374151;
}
.sched-divider::before, .sched-divider::after { content: ''; flex: 1; height: 1px; background: #e5e7eb; }
.sched-row { display: flex; align-items: center; gap: 12px; margin-bottom: 10px; }
.sched-day { width: 44px; flex-shrink: 0; color: #374151; font-weight: 500; font-size: 13px; }

/* 响应式 */
@media (max-width: 1024px) {
  .ctrl-body { flex-direction: column; }
  .ctrl-side { width: 100%; position: static; }
}
</style>
