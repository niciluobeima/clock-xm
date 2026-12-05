<template>
  <div>
    <!-- 模板编辑器（内嵌，新建/编辑时显示） -->
    <template-editor v-if="showEditor" :editing-id="editingId" @saved="onSaved" @back="onBack" />

    <!-- 模板列表 -->
    <template v-else>
      <el-card shadow="never" class="cc-card">
        <template #header>
          <div class="header">
            <div class="header-left">
              <div class="title">模板管理</div>
              <div class="desc">管理显示模板，设计自定义界面布局</div>
            </div>
            <div class="header-right">
              <el-input v-model="keyword" placeholder="请输入关键词以筛选信息" clearable style="width: 230px" />
              <el-button type="primary" @click="goCreate">新建模板</el-button>
            </div>
          </div>
        </template>

        <div class="tpl-grid">
          <div v-for="t in filteredTemplates" :key="t.templateId" class="tpl-card">
            <div class="tpl-preview" @click="preview(t)" :title="'点击放大预览 ' + t.templateName">
              <div class="tpl-preview-inner">
                <PreviewBox :layout-json="t.layoutJson" />
              </div>
            </div>
            <div class="tpl-body">
              <div class="tpl-head">
                <div class="tpl-name">{{ t.templateName }}</div>
                <div class="tpl-ops">
                  <el-icon class="tpl-op" title="预览" @click="preview(t)"><View /></el-icon>
                  <el-icon class="tpl-op" title="编辑" @click="goEdit(t.templateId)"><Edit /></el-icon>
                  <el-icon class="tpl-op tpl-op-danger" title="删除" @click="remove(t)"><Delete /></el-icon>
                </div>
              </div>
              <div class="tpl-desc">{{ t.remark || '暂无介绍' }}</div>
            </div>
          </div>
          <div v-if="!filteredTemplates.length" class="empty-tip">暂无模板，先创建一个</div>
        </div>
      </el-card>

      <el-dialog v-model="previewVisible" :title="'预览：' + previewName" width="1000px">
        <PreviewBox v-if="previewJson" :layout-json="previewJson" />
      </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { templateApi } from '@/api/clock'
import PreviewBox from './components/PreviewBox.vue'
import TemplateEditor from './template-editor.vue'

const templates = ref([])
const keyword = ref('')
const previewVisible = ref(false)
const previewName = ref('')
const previewJson = ref('')

const showEditor = ref(false)
const editingId = ref(null)

const filteredTemplates = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return templates.value
  return templates.value.filter(t =>
    (t.templateName || '').toLowerCase().includes(k) ||
    (t.templateId || '').toLowerCase().includes(k) ||
    (t.remark || '').toLowerCase().includes(k)
  )
})

async function load() {
  const r = await templateApi.list()
  templates.value = r.code === 0 ? (r.data || []) : []
}

function goCreate() {
  editingId.value = null
  showEditor.value = true
}

function goEdit(id) {
  editingId.value = id
  showEditor.value = true
}

function onSaved() {
  showEditor.value = false
  load()
}

function onBack() {
  showEditor.value = false
}

function preview(t) {
  previewName.value = t.templateName
  previewJson.value = t.layoutJson
  previewVisible.value = true
}

async function remove(t) {
  // 删除前引用检查：统计正在使用该模板的设备数
  let usedCount = 0
  try {
    const u = await templateApi.usage(t.templateId)
    usedCount = u.code === 0 ? ((u.data && u.data.count) || 0) : 0
  } catch (e) { /* 查不到按 0 处理 */ }
  const tip = usedCount > 0
    ? `该模板正被 ${usedCount} 台设备使用，删除后这些设备重启将不再显示该模板。是否仍要删除？`
    : '删除模板 ' + t.templateId + ' ?'
  try {
    await ElMessageBox.confirm(tip, '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await templateApi.remove(t.templateId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('失败：' + r.message)
}

onMounted(load)
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
.header { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }
.header-left .title { font-size: 16px; font-weight: 600; }
.header-left .desc { color: #909399; font-size: 12px; margin-top: 2px; }
.header-right { display: flex; gap: 8px; align-items: center; }

.tpl-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 24px; }
@media (max-width: 900px) { .tpl-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px) { .tpl-grid { grid-template-columns: 1fr; } }
.tpl-card { border: 1px solid #dcdfe6; border-radius: 8px; overflow: hidden; background: #fff; box-shadow: 0 2px 8px rgba(0,0,0,0.08); transition: box-shadow 0.2s, transform 0.2s; }
.tpl-card:hover { box-shadow: 0 6px 16px rgba(0,0,0,0.16); transform: translateY(-2px); }
.tpl-preview { cursor: zoom-in; background: #f5f7fa; display: flex; justify-content: center; align-items: center; padding: 16px; }
.tpl-preview-inner { width: 100%; border-radius: 6px; overflow: hidden; }
.tpl-body { padding: 10px 12px 12px; }
.tpl-head { display: flex; align-items: center; gap: 16px; }
.tpl-name { font-weight: 600; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; min-width: 0; }
.tpl-desc { color: #909399; font-size: 12px; margin-top: 2px; min-height: 17px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tpl-ops { display: flex; gap: 14px; align-items: center; flex-shrink: 0; margin-left: auto; }
.tpl-op { font-size: 18px; color: #909399; cursor: pointer; transition: color 0.2s; }
.tpl-op:hover { color: #409eff; }
.tpl-op-danger:hover { color: #f56c6c; }
.empty-tip { color: #909399; padding: 24px 0; text-align: center; grid-column: 1 / -1; }
</style>
