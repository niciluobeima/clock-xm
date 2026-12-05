<template>
  <div>
    <el-card shadow="never" class="cc-card">
      <template #header>新建素材</template>
      <el-form :inline="true">
        <el-form-item label="名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width: 110px">
            <el-option label="图片" value="image" />
            <el-option label="视频" value="video" />
          </el-select>
        </el-form-item>
        <el-form-item label="URL" style="width: 100%">
          <el-input v-model="form.url" placeholder="http://... 或点下方「上传文件」" />
        </el-form-item>
      </el-form>
      <div style="display:flex;gap:10px">
        <el-button type="primary" @click="create">创建素材</el-button>
        <el-upload :show-file-list="false" :http-request="upload" accept="image/*,video/*">
          <el-button>上传文件（图片/视频）</el-button>
        </el-upload>
      </div>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>素材列表</template>
      <el-table :data="materials" border stripe>
        <el-table-column prop="materialId" label="MaterialId" width="160" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="type" label="类型" width="80" />
        <el-table-column prop="url" label="URL" />
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button size="small" @click="preview(row)">预览</el-button>
            <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="previewVisible" :title="previewName" width="840px">
      <div style="display:flex;align-items:center;justify-content:center;background:#000;border-radius:8px;min-height:200px;overflow:hidden">
        <img v-if="previewType === 'image'" :src="previewUrl" style="max-width:100%;max-height:70vh" />
        <video v-else-if="previewType === 'video'" :src="previewUrl" controls autoplay style="max-width:100%;max-height:70vh" />
        <div v-else style="color:#fff;padding:24px;white-space:pre-wrap;word-break:break-all">{{ previewUrl }}</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { materialApi } from '@/api/clock'

const materials = ref([])
const form = ref({ name: '', type: 'image', url: '' })
const previewVisible = ref(false)
const previewName = ref('')
const previewType = ref('')
const previewUrl = ref('')

async function load() {
  const r = await materialApi.list()
  materials.value = r.code === 0 ? (r.data || []) : []
}

async function create() {
  if (!form.value.name.trim() || !form.value.url.trim()) return ElMessage.warning('请填写名称和 URL')
  const r = await materialApi.create({ name: form.value.name.trim(), type: form.value.type, url: form.value.url.trim() })
  r.code === 0 ? (ElMessage.success('创建成功'), form.value = { name: '', type: 'image', url: '' }, load()) : ElMessage.error('失败：' + r.message)
}

async function upload({ file }) {
  const fd = new FormData()
  fd.append('file', file)
  try {
    const r = await materialApi.upload(fd)
    if (r.code === 0) {
      form.value.name = (file.name || '').replace(/\.[^.]+$/, '')
      form.value.type = r.data.type || 'image'
      form.value.url = r.data.url || ''
      ElMessage.success('上传成功，URL 已填入，点「创建素材」保存')
    } else {
      ElMessage.error('上传失败：' + r.message)
    }
  } catch (e) {
    ElMessage.error('上传失败：网络错误')
  }
}

function preview(row) {
  previewName.value = row.name
  previewType.value = row.type
  previewUrl.value = row.url
  previewVisible.value = true
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除素材 ' + row.materialId + ' ?', '提示', { type: 'warning' })
  } catch (e) { return }
  const r = await materialApi.remove(row.materialId)
  r.code === 0 ? (ElMessage.success('已删除'), load()) : ElMessage.error('失败：' + r.message)
}

onMounted(load)
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
</style>
