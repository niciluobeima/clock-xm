<template>
  <el-card shadow="never">
    <template #header>
      <div style="display:flex;justify-content:space-between;align-items:center">
        <span>告警列表</span>
        <el-button size="small" type="danger" @click="removeAll">全部删除</el-button>
      </div>
    </template>
    <el-table :data="alarms" border stripe>
      <el-table-column prop="alarmId" label="AlarmId" width="160" />
      <el-table-column prop="deviceId" label="设备" width="170" />
      <el-table-column prop="type" label="类型" width="100" />
      <el-table-column label="级别" width="90">
        <template #default="{ row }">
          <el-tag :type="LEVEL_TYPES[row.level] || 'info'">{{ row.level }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="消息" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : 'success'">{{ row.status === 0 ? '未处理' : '已处理' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <el-button v-if="row.status === 0" size="small" @click="handle(row)">处理</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { alarmApi } from '@/api/clock'

const LEVEL_TYPES = { info: 'info', warn: 'warning', error: 'danger' }
const alarms = ref([])

async function load() {
  const r = await alarmApi.list()
  alarms.value = r.code === 0 ? (r.data || []) : []
}

async function handle(row) {
  const r = await alarmApi.handle(row.alarmId)
  r.code === 0 ? (ElMessage.success('已处理'), load()) : ElMessage.error('失败：' + r.message)
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除告警 ' + row.alarmId + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await alarmApi.remove(row.alarmId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('删除失败：' + r.message)
}

async function removeAll() {
  try {
    await ElMessageBox.confirm('确认清空所有告警？此操作不可恢复。', '警告', { type: 'warning' })
  } catch (e) { return }
  const r = await alarmApi.removeAll()
  r.code === 0 ? (ElMessage.success('已清空 ' + r.data.deleted + ' 条告警'), load()) : ElMessage.error('删除失败：' + r.message)
}

onMounted(load)
</script>
