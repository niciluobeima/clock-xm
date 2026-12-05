<template>
  <div>
    <el-card shadow="never" class="cc-card">
      <template #header>注册设备</template>
      <el-form :inline="true">
        <el-form-item label="设备名称">
          <el-input v-model="form.deviceName" placeholder="如：一号教室时钟" />
        </el-form-item>
        <el-form-item label="区域码">
          <el-input v-model="form.region" style="width: 100px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="register">注册</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>设备列表</span>
          <el-button size="small" type="primary" plain @click="groupVisible = true">分组管理</el-button>
        </div>
      </template>
      <div class="group-filter">
        <el-radio-group v-model="groupFilter" size="small">
          <el-radio-button label="all">全部</el-radio-button>
          <el-radio-button label="none">未分组</el-radio-button>
          <el-radio-button v-for="g in groups" :key="g.groupId" :label="g.groupId">{{ g.groupName }}</el-radio-button>
        </el-radio-group>
      </div>
      <el-table :data="filteredDevices" border stripe>
        <el-table-column prop="deviceId" label="DeviceId" width="180" />
        <el-table-column prop="deviceName" label="名称" />
        <el-table-column label="分组" width="130">
          <template #default="{ row }">
            <span :style="{ color: row.groupId ? '#374151' : '#c0c4cc' }">{{ groupNameOf(row.groupId) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="deviceType" label="类型" width="80" />
        <el-table-column prop="region" label="区域" width="80" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.online ? 'success' : 'info'">{{ row.online ? '在线' : '离线' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="亮度" width="90">
          <template #default="{ row }">
            {{ row.brightness != null ? row.brightness + '%' : '—' }}
          </template>
        </el-table-column>
        <el-table-column label="电源" width="90">
          <template #default="{ row }">
            <el-tag :type="powerTagType(row.powerState)">{{ powerText(row.powerState) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="定时开关机" min-width="170">
          <template #default="{ row }">
            <span :style="{ color: row.scheduleSummary === '未设置' ? '#c0c4cc' : '#374151' }">{{ row.scheduleSummary || '未设置' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="密钥" min-width="200">
          <template #default="{ row }">
            <template v-if="row.deviceSecret">
              <code class="secret">{{ row.deviceSecret }}</code>
              <el-button size="small" text type="primary" @click="copySecret(row.deviceSecret)">复制</el-button>
            </template>
            <span v-else style="color:#c0c4cc">重置密钥后生成</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="400">
          <template #default="{ row }">
            <el-select :model-value="row.groupId || ''" size="small" placeholder="入组" style="width:112px" @change="(v) => assignGroup(row, v)">
              <el-option label="未分组" value="" />
              <el-option v-for="g in groups" :key="g.groupId" :label="g.groupName" :value="g.groupId" />
            </el-select>
            <el-button size="small" type="primary" plain @click="screenshot(row)">截图</el-button>
            <el-button size="small" @click="resetSecret(row)">重置密钥</el-button>
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="groupVisible" title="分组管理" width="600px">
      <div style="display:flex;gap:8px;margin-bottom:14px">
        <el-input v-model="newGroupName" placeholder="新分组名称（如：一年级 / 门诊大厅 / 一楼中庭）" style="flex:1" @keyup.enter="createGroup" />
        <el-button type="primary" @click="createGroup">新建分组</el-button>
      </div>
      <el-table :data="groups" size="small" border>
        <el-table-column prop="groupName" label="分组名称" min-width="140" />
        <el-table-column label="设备" width="110">
          <template #default="{ row }">
            <span :style="{ color: (row.onlineCount || 0) > 0 ? '#67c23a' : '#909399' }">{{ row.onlineCount || 0 }}/{{ row.deviceCount || 0 }} 在线</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="renameGroup(row)">改名</el-button>
            <el-button size="small" text type="danger" @click="removeGroup(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="font-size:12px;color:#909399;margin-top:8px">删除分组不会删除设备，组内设备自动变为未分组</div>
    </el-dialog>

    <el-dialog v-model="secretVisible" title="设备密钥" width="480px">
      <p>DeviceId：<b>{{ secretInfo.deviceId }}</b></p>
      <p>DeviceSecret：<b>{{ secretInfo.deviceSecret }}</b>（仅此一次，请立即保存）</p>
    </el-dialog>

    <el-dialog v-model="shotVisible" :title="'设备截图 - ' + shotDeviceId" width="960px">
      <div style="text-align:center;background:#000;border-radius:8px;padding:8px">
        <img v-if="shotUrl" :src="shotUrl" style="max-width:100%;display:block" />
        <div v-else style="color:#94a3b8;padding:40px 0">截图中…</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deviceApi, commandApi, groupApi } from '@/api/clock'

const devices = ref([])
const form = ref({ deviceName: '', region: 'SZ' })
const secretVisible = ref(false)
const secretInfo = ref({})
const shotVisible = ref(false)
const shotUrl = ref('')
const shotDeviceId = ref('')

// ===== 分组 =====
const groups = ref([])
const groupFilter = ref('all')
const groupVisible = ref(false)
const newGroupName = ref('')

async function loadGroups() {
  const r = await groupApi.list()
  groups.value = r.code === 0 ? (r.data || []) : []
}

const filteredDevices = computed(() => {
  if (groupFilter.value === 'all') return devices.value
  if (groupFilter.value === 'none') return devices.value.filter(d => !d.groupId)
  return devices.value.filter(d => d.groupId === groupFilter.value)
})

function groupNameOf(groupId) {
  if (!groupId) return '未分组'
  const g = groups.value.find(x => x.groupId === groupId)
  return g ? g.groupName : '未分组'
}

async function assignGroup(row, groupId) {
  const r = await groupApi.assignDevice({ deviceId: row.deviceId, groupId: groupId || null })
  r.code === 0 ? (ElMessage.success('已更新分组'), load(), loadGroups()) : ElMessage.error('更新失败：' + r.message)
}

async function createGroup() {
  const name = newGroupName.value.trim()
  if (!name) return ElMessage.warning('请输入分组名称')
  const r = await groupApi.create({ groupName: name, remark: '' })
  r.code === 0 ? (ElMessage.success('分组已创建'), newGroupName.value = '', loadGroups()) : ElMessage.error('创建失败：' + r.message)
}

async function renameGroup(row) {
  try {
    const { value } = await ElMessageBox.prompt('修改分组名称', '改名', { inputValue: row.groupName, confirmButtonText: '保存', cancelButtonText: '取消' })
    const name = (value || '').trim()
    if (!name) return
    const r = await groupApi.update(row.groupId, { groupName: name, remark: row.remark })
    r.code === 0 ? (ElMessage.success('已改名'), loadGroups()) : ElMessage.error('修改失败：' + r.message)
  } catch (e) { /* 取消 */ }
}

async function removeGroup(row) {
  try {
    await ElMessageBox.confirm(`删除分组「${row.groupName}」？组内 ${row.deviceCount || 0} 台设备将变为未分组。`, '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await groupApi.remove(row.groupId)
  r.code === 0 ? (ElMessage.success('已删除'), loadGroups(), load()) : ElMessage.error('删除失败：' + r.message)
}

async function load() {
  const r = await deviceApi.list()
  devices.value = r.code === 0 ? (r.data || []) : []
}

// 自动刷新设备状态：每 10 秒静默拉取一次（与控制中心一致）
let autoTimer = null
function startAutoRefresh() {
  autoTimer = setInterval(() => { load() }, 10000)
}

function powerText(s) {
  return { on: '开机', off: '休眠', rebooting: '重启中' }[s] || s || '—'
}

function powerTagType(s) {
  return { on: 'success', off: 'info', rebooting: 'warning' }[s] || 'info'
}

async function register() {
  if (!form.value.deviceName.trim()) return ElMessage.warning('请填写设备名称')
  const r = await deviceApi.register({ deviceName: form.value.deviceName.trim(), deviceType: 'LCD', region: form.value.region.trim() || 'SZ' })
  if (r.code === 0) {
    secretInfo.value = r.data
    secretVisible.value = true
    form.value.deviceName = ''
    load()
  } else {
    ElMessage.error('注册失败：' + r.message)
  }
}

async function resetSecret(row) {
  try {
    await ElMessageBox.confirm('重置设备 ' + row.deviceId + ' 的密钥？旧密钥将立即失效。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await deviceApi.resetSecret(row.deviceId)
  if (r.code === 0) {
    secretInfo.value = r.data
    secretVisible.value = true
    load()
  } else {
    ElMessage.error('重置失败：' + r.message)
  }
}

async function copySecret(s) {
  try {
    await navigator.clipboard.writeText(s)
    ElMessage.success('密钥已复制')
  } catch (e) {
    ElMessage.warning('复制失败，请手动选中复制')
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('确认删除设备 ' + row.deviceId + ' ？删除后无法恢复。', '警告', { type: 'warning' })
  } catch (e) { return }
  const r = await deviceApi.remove(row.deviceId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('删除失败：' + r.message)
}

// 远程截图：下发命令 → 轮询回执 → 弹窗显示截图
async function screenshot(row) {
  const r = await commandApi.create({ deviceId: row.deviceId, action: 'screenshot', params: {}, timeoutSeconds: 30 })
  if (r.code !== 0 || !r.data || !r.data.commandId) {
    return ElMessage.error('截图命令下发失败：' + (r.message || '未知'))
  }
  const commandId = r.data.commandId
  shotDeviceId.value = row.deviceId
  shotUrl.value = ''
  shotVisible.value = true
  ElMessage.info('已下发截图命令，等待设备回传…')
  // 轮询回执，最多 30 秒
  for (let i = 0; i < 30; i++) {
    await new Promise(res => setTimeout(res, 1000))
    const q = await commandApi.get(commandId)
    if (q.code !== 0 || !q.data) continue
    const st = q.data.status
    const msg = q.data.ackMessage || ''
    if (st === 'acked') {
      const m = msg.match(/截图成功:\s*(\S+)/)
      if (m) {
        shotUrl.value = m[1] + '?t=' + Date.now()
      } else {
        shotUrl.value = ''
        ElMessage.warning('截图已回执但未带 URL：' + msg)
      }
      return
    }
    if (st === 'failed' || st === 'timeout') {
      shotVisible.value = false
      ElMessage.error('截图失败：' + msg)
      return
    }
  }
  shotVisible.value = false
  ElMessage.warning('等待回执超时，请稍后到「命令管理」查看结果')
}

onMounted(() => {
  load()
  loadGroups()
  startAutoRefresh()
})
onBeforeUnmount(() => {
  if (autoTimer) clearInterval(autoTimer)
})
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
.secret { font-family: Consolas, monospace; font-size: 12px; word-break: break-all; }
.group-filter { margin-bottom: 12px; display: flex; flex-wrap: wrap; }
.group-filter :deep(.el-radio-button__inner) { padding: 5px 14px; }
</style>
