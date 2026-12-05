<template>
  <el-card shadow="never">
    <template #header>
      <div style="display:flex;justify-content:space-between;align-items:center">
        <span>温湿度采集盒（采集盒上报数据入库，屏模板组件显示最新值）</span>
        <el-button type="primary" @click="openAdd">新增采集盒</el-button>
      </div>
    </template>

    <el-table :data="list" border stripe size="small" v-loading="loading">
      <el-table-column prop="sensorName" label="名称" min-width="120" />
      <el-table-column prop="sensorId" label="采集盒 ID" min-width="130" />
      <el-table-column label="最新温湿度" width="150">
        <template #default="{ row }">
          <span v-if="row.lastReportTime">
            {{ row.temp != null ? row.temp + '℃' : '--' }} / {{ row.humidity != null ? row.humidity + '%' : '--' }}
          </span>
          <span v-else style="color:#c0c4cc">未上报</span>
        </template>
      </el-table-column>
      <el-table-column label="数据时效" width="100">
        <template #default="{ row }">
          <el-tag :type="fresh(row) ? 'success' : 'danger'" size="small">{{ fresh(row) ? '正常' : '超时' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastReportTime" label="最近上报" width="160">
        <template #default="{ row }">{{ row.lastReportTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="绑定屏" width="120">
        <template #default="{ row }">
          <el-select
            :model-value="bindMap[row.sensorId] || ''"
            size="small"
            placeholder="选择屏"
            clearable
            style="width:100%"
            @change="(v) => bindDevice(row, v)">
            <el-option v-for="d in devices" :key="d.deviceId" :label="d.deviceName || d.deviceId" :value="d.deviceId" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="removeSensor(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑采集盒' : '新增采集盒'" width="420px">
      <el-form label-width="90px">
        <el-form-item label="名称">
          <el-input v-model="form.sensorName" placeholder="如：一号教室" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 新增成功后密钥展示 -->
    <el-dialog v-model="secretVisible" title="采集盒已创建（密钥仅显示这一次！）" width="480px" :close-on-click-modal="false">
      <el-alert type="warning" :closable="false" title="请立即复制下面的密钥，烧录进采集盒固件。关闭后不再显示！" />
      <div style="margin:14px 0">
        <div style="margin-bottom:6px">采集盒 ID：<b>{{ created.sensorId }}</b></div>
        <div>采集盒密钥：<b style="color:#d9534f">{{ created.sensorSecret }}</b></div>
      </div>
      <template #footer>
        <el-button type="primary" @click="secretVisible = false">我已保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { sensorApi, deviceApi } from '@/api/clock'

const list = ref([])
const devices = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const secretVisible = ref(false)
const editingId = ref(null)
const form = ref({ sensorName: '', status: 1, remark: '' })
const created = ref({})

const bindMap = computed(() => {
  const m = {}
  for (const d of devices.value) {
    if (d.sensorId) m[d.sensorId] = d.deviceId
  }
  return m
})

async function load(showLoading = true) {
  if (showLoading) loading.value = true
  try {
    const r = await sensorApi.list()
    if (r.code === 0) list.value = r.data || []
    const rd = await deviceApi.list()
    if (rd.code === 0) devices.value = rd.data || []
  } finally {
    loading.value = false
  }
}

// 每 5 秒静默刷新最新温湿度（不闪 loading）
let refreshTimer = null

function fresh(row) {
  if (!row.lastReportTime) return false
  return Date.now() - new Date(row.lastReportTime.replace(/-/g, '/')).getTime() < 180000
}

function openAdd() {
  editingId.value = null
  form.value = { sensorName: '', status: 1, remark: '' }
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.sensorId
  form.value = { sensorName: row.sensorName, status: row.status, remark: row.remark || '' }
  dialogVisible.value = true
}

async function save() {
  if (!form.value.sensorName.trim()) return ElMessage.warning('请输入名称')
  if (editingId.value) {
    const r = await sensorApi.update(editingId.value, form.value)
    r.code === 0 ? ElMessage.success('已保存') : ElMessage.error(r.message || '失败')
  } else {
    const r = await sensorApi.add(form.value)
    if (r.code === 0) {
      created.value = r.data || {}
      secretVisible.value = true
    } else {
      ElMessage.error(r.message || '失败')
    }
  }
  dialogVisible.value = false
  load()
}

async function removeSensor(row) {
  try {
    await ElMessageBox.confirm('确认删除采集盒 ' + row.sensorName + '？绑定它的屏将失去温湿度数据。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await sensorApi.remove(row.sensorId)
  r.code === 0 ? ElMessage.success('已删除') : ElMessage.error(r.message || '失败')
  load()
}

async function bindDevice(row, deviceId) {
  let r
  if (deviceId) {
    r = await sensorApi.bindDevice(row.sensorId, deviceId)
  } else {
    const cur = devices.value.find(d => d.sensorId === row.sensorId)
    r = cur ? await sensorApi.unbindDevice(row.sensorId, cur.deviceId) : { code: 0 }
  }
  r.code === 0 ? ElMessage.success('绑定已更新') : ElMessage.error(r.message || '失败')
  load()
}

onMounted(() => {
  load()
  refreshTimer = setInterval(() => load(false), 1000)
})

onBeforeUnmount(() => {
  if (refreshTimer) clearInterval(refreshTimer)
})
</script>
