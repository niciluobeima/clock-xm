<template>
  <div>
    <el-card shadow="never" class="cc-card">
      <template #header>新建固件</template>
      <el-form :inline="true">
        <el-form-item label="版本号">
          <el-input v-model="form.version" placeholder="如 1.1.0" style="width:180px" />
        </el-form-item>
        <el-form-item label="APK 文件">
          <el-upload :http-request="uploadApk" :show-file-list="false" accept=".apk">
            <el-button type="primary" plain>上传 APK</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item v-if="form.fileUrl" label="文件">
          <el-tag type="success">{{ form.fileUrl }}</el-tag>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="create">创建固件</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>固件列表</template>
      <el-table :data="firmwares" border stripe>
        <el-table-column prop="firmwareId" label="FirmwareId" width="150" />
        <el-table-column prop="version" label="版本" width="110" />
        <el-table-column prop="fileUrl" label="URL" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openUpgrade(row)">创建升级任务</el-button>
            <el-button size="small" type="danger" text @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>升级任务</template>
      <el-table :data="tasks" border stripe>
        <el-table-column prop="taskId" label="TaskId" width="150" />
        <el-table-column label="固件" width="140">
          <template #default="{ row }">{{ firmwareName(row.firmwareId) }}</template>
        </el-table-column>
        <el-table-column prop="deviceId" label="设备" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="结果 / 原因">
          <template #default="{ row }">{{ row.message || '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ row.createdAt }}</template>
        </el-table-column>
        <el-table-column label="完成时间" width="170">
          <template #default="{ row }">{{ row.finishedAt || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button size="small" type="danger" text @click="removeTask(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="upgradeVisible" title="创建升级任务" width="420px">
      <el-form label-width="90px">
        <el-form-item label="固件">
          <el-input :model-value="upgradeForm.firmwareId" disabled />
        </el-form-item>
        <el-form-item label="目标设备">
          <el-input v-model="upgradeForm.deviceId" placeholder="DeviceId" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="upgradeVisible = false">取消</el-button>
        <el-button type="primary" @click="doUpgrade">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { firmwareApi } from '@/api/clock'

const firmwares = ref([])
const tasks = ref([])
const form = ref({ version: '', fileUrl: '' })
const upgradeVisible = ref(false)
const upgradeForm = ref({ firmwareId: '', deviceId: '' })
let taskTimer = null

async function load() {
  const r = await firmwareApi.list()
  firmwares.value = r.code === 0 ? (r.data || []) : []
}

async function loadTasks() {
  const r = await firmwareApi.listUpgrade()
  tasks.value = r.code === 0 ? (r.data || []) : []
}

function firmwareName(fid) {
  const f = firmwares.value.find(x => x.firmwareId === fid)
  return f ? f.version : fid
}

function statusText(s) {
  return { pending: '待执行', running: '执行中', done: '成功', failed: '失败' }[s] || s || '—'
}
function statusType(s) {
  return { pending: 'info', running: 'warning', done: 'success', failed: 'danger' }[s] || 'info'
}

function uploadApk(options) {
  const fd = new FormData()
  fd.append('file', options.file)
  firmwareApi.upload(fd).then(r => {
    if (r.code === 0 && r.data && r.data.url) {
      form.value.fileUrl = r.data.url
      ElMessage.success('APK 上传成功')
    } else {
      ElMessage.error('上传失败：' + r.message)
    }
    options.onSuccess && options.onSuccess(r)
  }).catch(e => {
    ElMessage.error('上传异常')
    options.onError && options.onError(e)
  })
}

async function create() {
  if (!form.value.version.trim() || !form.value.fileUrl.trim()) return ElMessage.warning('请填写版本并上传 APK')
  const r = await firmwareApi.create({ version: form.value.version.trim(), fileUrl: form.value.fileUrl.trim() })
  r.code === 0 ? (ElMessage.success('创建成功'), form.value = { version: '', fileUrl: '' }, load()) : ElMessage.error('失败：' + r.message)
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除固件 ' + row.firmwareId + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await firmwareApi.remove(row.firmwareId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('失败：' + r.message)
}

function openUpgrade(row) {
  upgradeForm.value = { firmwareId: row.firmwareId, deviceId: '' }
  upgradeVisible.value = true
}

async function doUpgrade() {
  if (!upgradeForm.value.deviceId.trim()) return ElMessage.warning('请填写目标设备 DeviceId')
  const r = await firmwareApi.upgrade({ firmwareId: upgradeForm.value.firmwareId, deviceId: upgradeForm.value.deviceId.trim() })
  r.code === 0 ? (ElMessage.success('升级任务已创建'), upgradeVisible.value = false, loadTasks()) : ElMessage.error('失败：' + r.message)
}

async function removeTask(row) {
  try {
    await ElMessageBox.confirm('删除升级任务 ' + row.taskId + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await firmwareApi.removeTask(row.taskId)
  r.code === 0 ? (ElMessage.success('已删除'), loadTasks()) : ElMessage.error('删除失败：' + r.message)
}

onMounted(() => {
  load()
  loadTasks()
  taskTimer = setInterval(loadTasks, 5000)
})
onBeforeUnmount(() => {
  if (taskTimer) clearInterval(taskTimer)
})
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
</style>
