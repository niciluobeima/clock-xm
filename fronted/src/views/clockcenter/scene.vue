<template>
  <div>
    <el-card shadow="never" class="cc-card exit-card">
      <div class="exit-bar">
        <div>
          <div class="exit-title">退出场景</div>
          <div class="exit-desc">一键让所有设备恢复到应用场景前的模板</div>
        </div>
        <el-button type="danger" size="large" @click="exit">退出场景</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>新建场景</template>
      <el-form label-width="90px" style="max-width: 760px">
        <el-form-item label="场景名称">
          <el-input v-model="form.sceneName" placeholder="如：考试模式" style="width: 240px" />
        </el-form-item>
        <el-form-item label="默认模板">
          <el-select v-model="form.templateId" placeholder="未单独指定的设备用此模板" clearable style="width: 280px">
            <el-option v-for="t in templates" :key="t.templateId" :label="t.templateName" :value="t.templateId" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备覆盖">
          <div style="width: 100%">
            <div v-for="(m, i) in form.deviceTemplates" :key="i" style="display:flex;gap:8px;margin-bottom:8px;align-items:center">
              <el-select v-model="m.deviceId" placeholder="选择设备" filterable style="width: 240px">
                <el-option v-for="d in devices" :key="d.deviceId" :label="d.deviceName" :value="d.deviceId" />
              </el-select>
              <el-select v-model="m.templateId" placeholder="选择模板" style="width: 200px">
                <el-option v-for="t in templates" :key="t.templateId" :label="t.templateName" :value="t.templateId" />
              </el-select>
              <el-button link type="danger" @click="form.deviceTemplates.splice(i, 1)">删除</el-button>
            </div>
            <el-button size="small" @click="form.deviceTemplates.push({ deviceId: '', templateId: '' })">+ 添加设备覆盖</el-button>
            <div style="font-size: 11px; color: #909399; margin-top: 4px">可选：给特定设备指定与默认模板不同的模板</div>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="create">创建场景</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>场景列表</template>
      <el-table :data="scenes" border stripe>
        <el-table-column prop="sceneName" label="名称" />
        <el-table-column label="默认模板" width="150">
          <template #default="{ row }">{{ templateName(row.templateId) || '—' }}</template>
        </el-table-column>
        <el-table-column label="设备覆盖" min-width="280">
          <template #default="{ row }">
            <template v-if="row.devices && row.devices.length">
              <el-tag v-for="d in row.devices" :key="d.deviceId" size="small" style="margin: 2px">
                {{ deviceName(d.deviceId) }} → {{ templateName(d.templateId) }}
              </el-tag>
            </template>
            <span v-else style="color: #c0c4cc">无（全部用默认模板）</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="apply(row)">应用</el-button>
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { sceneApi, templateApi, deviceApi } from '@/api/clock'

const scenes = ref([])
const templates = ref([])
const devices = ref([])
const form = ref({ sceneName: '', templateId: '', deviceTemplates: [] })

async function loadTemplates() {
  const r = await templateApi.list()
  templates.value = r.code === 0 ? (r.data || []) : []
}

async function loadDevices() {
  const r = await deviceApi.list()
  devices.value = r.code === 0 ? (r.data || []) : []
}

async function load() {
  const r = await sceneApi.list()
  scenes.value = r.code === 0 ? (r.data || []) : []
}

function templateName(id) {
  const t = templates.value.find(x => x.templateId === id)
  return t ? t.templateName : id
}

function deviceName(id) {
  const d = devices.value.find(x => x.deviceId === id)
  return d ? d.deviceName : id
}

async function create() {
  if (!form.value.sceneName.trim()) return ElMessage.warning('请填写场景名称')
  const deviceTemplates = (form.value.deviceTemplates || []).filter(m => m.deviceId && m.templateId)
  const r = await sceneApi.create({
    sceneName: form.value.sceneName.trim(),
    templateId: form.value.templateId || null,
    deviceTemplates
  })
  r.code === 0 ? (ElMessage.success('创建成功'), resetForm(), load()) : ElMessage.error('失败：' + r.message)
}

function resetForm() {
  form.value = { sceneName: '', templateId: '', deviceTemplates: [] }
}

async function apply(row) {
  const r = await sceneApi.apply(row.sceneId)
  r.code === 0 ? ElMessage.success('已应用到 ' + r.data.count + ' 台设备') : ElMessage.error('失败：' + r.message)
}

async function exit() {
  try {
    await ElMessageBox.confirm('退出场景？所有设备将恢复到应用场景前的模板。', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await sceneApi.exit()
  r.code === 0 ? ElMessage.success('已退出场景（' + r.data.count + ' 台设备恢复）') : ElMessage.error('失败：' + r.message)
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除场景 ' + row.sceneName + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await sceneApi.remove(row.sceneId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('失败：' + r.message)
}

onMounted(() => { loadTemplates(); loadDevices(); load() })
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
.exit-card { background: #fff5f5; border: 1px solid #fde2e2; position: sticky; top: 0; z-index: 10; }
.exit-bar { display: flex; justify-content: space-between; align-items: center; gap: 16px; }
.exit-title { font-size: 15px; font-weight: 600; color: #b91c1c; }
.exit-desc { font-size: 13px; color: #909399; margin-top: 4px; }
</style>
