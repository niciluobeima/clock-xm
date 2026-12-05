<template>
  <div style="max-width:1280px;margin:0 auto">
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px">
      <h2 style="margin:0;font-size:16px">{{ editingTemplateId ? '编辑布局：' + editorName : '创建模板' }}</h2>
      <div style="display:flex;gap:10px">
        <el-button type="primary" @click="save">保存模板</el-button>
        <el-button @click="back">返回模板列表</el-button>
      </div>
    </div>

    <div style="margin-bottom:12px;display:flex;gap:20px;flex-wrap:wrap">
      <div>
        <label class="el-form-item__label">模板名称</label>
        <el-input v-model="editorName" placeholder="请输入模板名称" style="width:280px" />
      </div>
      <div>
        <label class="el-form-item__label">介绍</label>
        <el-input v-model="editorRemark" placeholder="介绍模板用途（可选）" style="width:360px" />
      </div>
    </div>

    <div class="editor-layout">
      <div class="editor-main">
        <div class="editor-tip">点下方按钮添加组件 · 拖动调整位置 · 拖边缘缩放 · 单击组件在右侧修改属性</div>
        <div class="editor-toolbar">
          <el-button size="small" v-for="w in WIDGETS" :key="w.type" @click="addWidget(w.type)">＋{{ w.label }}</el-button>
        </div>
        <div class="editor-bgbar">
          <span>背景色：</span>
          <button v-for="c in BG_COLORS" :key="c" class="bg-swatch" :class="{ active: background === c }" :style="{ background: c }" @click="setBackground(c)"></button>
          <input type="color" :value="background" @input="setBackground($event.target.value)" style="width:34px;height:26px;border:none;background:none;cursor:pointer;padding:0" />
        </div>
        <div class="editor-bgbar">
          <span>背景图：</span>
          <el-select v-model="backgroundImage" size="small" style="width:180px" @change="v => setBgImage(v)">
            <el-option label="无（纯色背景）" value="" />
            <el-option v-for="m in imageMaterials" :key="m.materialId" :label="m.name" :value="m.url" />
          </el-select>
          <span style="margin-left:8px">填充：</span>
          <el-select v-model="backgroundImageFit" size="small" style="width:120px">
            <el-option label="铺满(裁边)" value="cover" />
            <el-option label="完整(留白)" value="contain" />
            <el-option label="拉伸(变形)" value="fill" />
          </el-select>
          <el-button size="small" @click="setBgImage('')">清除</el-button>
          <span style="margin-left:8px">背景视频：</span>
          <el-select v-model="backgroundVideo" size="small" style="width:180px" @change="v => setBgVideo(v)">
            <el-option label="无" value="" />
            <el-option v-for="m in videoMaterials" :key="m.materialId" :label="m.name" :value="m.url" />
          </el-select>
          <el-button size="small" @click="setBgVideo('')">清除</el-button>
        </div>

        <div class="editor-wrap" ref="wrapRef">
          <div class="editor-bg-layer" v-html="bgLayerHtml"></div>
          <div class="editor-canvas" :style="{ transform: 'scale(' + canvasScale + ')' }" @mousedown="onCanvasMouseDown">
            <div v-for="(w, i) in widgets" :key="i" class="editor-widget" :class="{ selected: i === selectedIdx }"
                 :data-index="i"
                 :style="widgetStyle(w)">
              <div v-html="widgetHtml(w)"></div>
            </div>
          </div>
        </div>
      </div>

      <div class="editor-side">
        <div class="props-panel">
          <div v-if="selected == null" class="pp-empty">单击画布中的组件<br>在此修改它的属性</div>
          <template v-else>
            <div class="pp-head">
              <b>{{ widgetLabel(selected) }}</b>
              <el-button size="small" type="danger" @click="deleteSelected">删除</el-button>
            </div>
            <div class="pp-body">
              <div v-for="f in widgetSchema(selected)" :key="f.key" class="prop-row">
                <label>{{ f.label }}</label>
                <template v-if="f.type === 'color'">
                  <div class="prop-color">
                    <input type="color" :value="selected.props[f.key] || '#ffffff'" @input="updateProp(f.key, $event.target.value)" />
                    <el-input :model-value="selected.props[f.key] || '#ffffff'" size="small" @input="updateProp(f.key, $event)" />
                  </div>
                </template>
                <template v-else-if="f.type === 'range'">
                  <div class="prop-range">
                    <el-slider :model-value="numVal(selected.props[f.key], f.min)" :min="f.min" :max="f.max" @input="updateProp(f.key, $event)" />
                    <el-input-number :model-value="numVal(selected.props[f.key], f.min)" :min="f.min" :max="f.max" size="small" style="width:74px" @change="updateProp(f.key, $event)" />
                  </div>
                </template>
                <template v-else-if="f.type === 'select'">
                  <el-select :model-value="selected.props[f.key] || f.options[0][0]" size="small" @change="updateProp(f.key, $event)">
                    <el-option v-for="[v, t] in f.options" :key="v" :label="t" :value="v" />
                  </el-select>
                </template>
                <template v-else-if="f.type === 'switch'">
                  <el-switch :model-value="selected.props[f.key] !== false" @change="updateProp(f.key, $event)" />
                </template>
                <template v-else-if="f.type === 'textarea'">
                  <el-input :model-value="selected.props[f.key] || ''" type="textarea" :rows="2" @input="updateProp(f.key, $event)" />
                </template>
                <template v-else>
                  <el-input :model-value="selected.props[f.key] || ''" size="small" @input="updateProp(f.key, $event)" />
                </template>
              </div>
              <div v-if="selected.type === 'clock' && selected.style === 'digital'" style="margin-top:16px;border-top:1px solid #e5e7eb;padding-top:14px">
                <el-button size="small" @click="splitDigitalDate">拆分出日期</el-button>
                <div style="font-size:11px;color:#6b7280;margin-top:6px">把时间与日期拆成两个独立组件，可分别缩放/定位</div>
              </div>
              <div v-if="selected.type === 'countdown'" style="margin-top:16px;border-top:1px solid #e5e7eb;padding-top:14px">
                <el-button size="small" @click="splitCountdownTitle">拆分出标题</el-button>
                <div style="font-size:11px;color:#6b7280;margin-top:6px">把标题与倒计时数字拆成两个独立组件，可分别修改文字/颜色/位置</div>
              </div>
              <div v-if="selected.type === 'notice'" style="margin-top:16px;border-top:1px solid #e5e7eb;padding-top:14px">
                <el-button size="small" @click="splitNoticeTitle">拆分出标题</el-button>
                <div style="font-size:11px;color:#6b7280;margin-top:6px">把标题与通知内容拆成两个独立组件，可分别修改文字/颜色/位置</div>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { templateApi, materialApi } from '@/api/clock'
import CCRender from '@/utils/ccrender'

const props = defineProps({
  editingId: { type: String, default: null }
})
const emit = defineEmits(['saved', 'back'])

const WIDGETS = [
  { type: 'pointer', label: '指针时钟' }, { type: 'digital', label: '数字时钟' },
  { type: 'flipclock', label: '翻页时钟' },
  { type: 'date', label: '日期' }, { type: 'weather', label: '天气' },
  { type: 'temperature', label: '温度' }, { type: 'humidity', label: '湿度' },
  { type: 'countdown', label: '倒计时' }, { type: 'notice', label: '通知' },
  { type: 'title', label: '标题' }, { type: 'body', label: '正文' }
]
const BG_COLORS = ['#000000', '#0f172a', '#1e293b', '#ffffff', '#166534', '#7c2d12']

const DATE_FORMAT_OPTIONS = [['full', '年月日+星期'], ['ymd', '年月日'], ['md_week', '月日+星期'], ['week', '仅星期'], ['md', '月日']]
const NUMERAL_OPTIONS = [['arabic', '阿拉伯数字'], ['roman', '罗马数字'], ['dots', '圆点'], ['none', '无数字']]
const WIDGET_SCHEMA = {
  pointer: [
    { key: 'face', label: '表盘颜色', type: 'color' },
    { key: 'numeral', label: '数字类型', type: 'select', options: NUMERAL_OPTIONS },
    { key: 'showSecond', label: '显示秒针', type: 'switch' }
  ],
  digital: [
    { key: 'color', label: '文字颜色', type: 'color' },
    { key: 'fontSize', label: '字号', type: 'range', min: 12, max: 200 },
    { key: 'showDate', label: '显示日期', type: 'switch' }
  ],
  flipclock: [
    { key: 'color', label: '数字颜色', type: 'color' },
    { key: 'card', label: '卡片颜色', type: 'color' },
    { key: 'fontSize', label: '字号', type: 'range', min: 24, max: 200 },
    { key: 'showSecond', label: '显示秒', type: 'switch' }
  ],
  date: [
    { key: 'format', label: '格式', type: 'select', options: DATE_FORMAT_OPTIONS },
    { key: 'color', label: '文字颜色', type: 'color' },
    { key: 'fontSize', label: '字号', type: 'range', min: 10, max: 120 },
    { key: 'label', label: '标签', type: 'text' }
  ],
  weather: [
    { key: 'city', label: '城市', type: 'text' },
    { key: 'color', label: '温度颜色', type: 'color' },
    { key: 'cityFontSize', label: '城市字号', type: 'range', min: 10, max: 80 },
    { key: 'cityColor', label: '城市颜色', type: 'color' },
    { key: 'statusFontSize', label: '状态字号', type: 'range', min: 10, max: 80 },
    { key: 'statusColor', label: '状态颜色', type: 'color' }
  ],
  temperature: [
    { key: 'prefix', label: '前缀标签', type: 'text' },
    { key: 'prefixFontSize', label: '前缀字号', type: 'range', min: 8, max: 80 },
    { key: 'color', label: '数值颜色', type: 'color' },
    { key: 'fontSize', label: '数值字号', type: 'range', min: 12, max: 120 },
    { key: 'unitFontSize', label: '单位字号', type: 'range', min: 8, max: 80 }
  ],
  humidity: [
    { key: 'prefix', label: '前缀标签', type: 'text' },
    { key: 'prefixFontSize', label: '前缀字号', type: 'range', min: 8, max: 80 },
    { key: 'color', label: '数值颜色', type: 'color' },
    { key: 'fontSize', label: '数值字号', type: 'range', min: 12, max: 120 },
    { key: 'unitFontSize', label: '单位字号', type: 'range', min: 8, max: 80 }
  ],
  countdown: [
    { key: 'title', label: '标题', type: 'text' },
    { key: 'targetTime', label: '目标时间', type: 'text' },
    { key: 'color', label: '数字颜色', type: 'color' },
    { key: 'titleColor', label: '标题颜色', type: 'color' },
    { key: 'fontSize', label: '数字字号', type: 'range', min: 12, max: 200 }
  ],
  notice: [
    { key: 'title', label: '标题', type: 'text' },
    { key: 'content', label: '内容', type: 'textarea' },
    { key: 'titleColor', label: '标题颜色', type: 'color' },
    { key: 'contentColor', label: '内容颜色', type: 'color' }
  ],
  title: [
    { key: 'content', label: '内容', type: 'textarea' },
    { key: 'color', label: '文字颜色', type: 'color' },
    { key: 'fontSize', label: '字号', type: 'range', min: 10, max: 200 }
  ],
  body: [
    { key: 'content', label: '内容', type: 'textarea' },
    { key: 'color', label: '文字颜色', type: 'color' },
    { key: 'fontSize', label: '字号', type: 'range', min: 10, max: 200 }
  ]
}

const editingTemplateId = ref(props.editingId || null)
const editorName = ref('')
const editorRemark = ref('')
const widgets = ref([])
const selectedIdx = ref(null)
const background = ref('#000000')
const backgroundImage = ref('')
const backgroundVideo = ref('')
const backgroundImageFit = ref('cover')
const imageMaterials = ref([])
const videoMaterials = ref([])
const wrapRef = ref(null)
const canvasScale = ref(1)

const selected = computed(() => (selectedIdx.value != null ? widgets.value[selectedIdx.value] : null))

const bgLayerHtml = computed(() => {
  if (backgroundVideo.value) {
    return `<video src="${escAttr(backgroundVideo.value)}" autoplay muted loop playsinline style="position:absolute;left:0;top:0;width:100%;height:100%;object-fit:cover"></video>`
  }
  if (backgroundImage.value) {
    return `<img src="${escAttr(backgroundImage.value)}" style="position:absolute;left:0;top:0;width:100%;height:100%;object-fit:${backgroundImageFit.value}">`
  }
  return ''
})

function escAttr(s) {
  return String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
}
function numVal(v, def) { const n = Number(v); return isFinite(n) ? n : def }

function widgetSchema(w) {
  if (w.type === 'clock') return WIDGET_SCHEMA[w.style === 'pointer' ? 'pointer' : 'digital'] || []
  return WIDGET_SCHEMA[w.type] || []
}
function widgetLabel(w) {
  if (w.type === 'clock') return w.style === 'pointer' ? '指针时钟' : '数字时钟'
  return ({ flipclock: '翻页时钟', date: '日期', weather: '天气', temperature: '温度', humidity: '湿度', countdown: '倒计时', notice: '通知', title: '标题', body: '正文' })[w.type] || '组件'
}
function widgetHtml(w) {
  return CCRender.renderWidget(w)
}
function widgetStyle(w) {
  const { sx, sy } = CCRender.scaleOf(w)
  return { left: (w.x || 0) + '%', top: (w.y || 0) + '%', transform: `translate(-50%,-50%) scale(${sx},${sy})` }
}

function measure() {
  const el = wrapRef.value
  if (el) {
    canvasScale.value = el.clientWidth / 1920
    el.style.height = Math.round(510 * canvasScale.value) + 'px'
  }
}

function addWidget(type) {
  const defaults = {
    pointer: { type: 'clock', style: 'pointer', props: { showSecond: true, face: '#ffffff', numeral: 'arabic' } },
    digital: { type: 'clock', style: 'digital', props: { fontSize: 72, showDate: true, color: '#ffffff' } },
    flipclock: { type: 'flipclock', props: { color: '#ffffff', card: '#1a1a1a', fontSize: 88, showSecond: true } },
    date: { type: 'date', props: { label: '' } },
    weather: { type: 'weather', props: { city: '苏州' } },
    temperature: { type: 'temperature', props: { color: '#ffffff', fontSize: 44, unitFontSize: 26, prefix: '温度：', prefixFontSize: 26 } },
    humidity: { type: 'humidity', props: { color: '#ffffff', fontSize: 44, unitFontSize: 26, prefix: '湿度：', prefixFontSize: 26 } },
    countdown: { type: 'countdown', props: { title: '', targetTime: '' } },
    notice: { type: 'notice', props: { title: '通知', content: '' } },
    title: { type: 'title', props: { content: '标题文字' } },
    body: { type: 'body', props: { content: '正文内容' } }
  }
  const w = defaults[type]
  if (!w) return
  widgets.value.push({ ...w, x: 50, y: 50, scale: 1 })
  selectedIdx.value = widgets.value.length - 1
  afterRender()
}

function selectWidget(i) { selectedIdx.value = i }
function deleteSelected() {
  if (selectedIdx.value == null) return
  widgets.value.splice(selectedIdx.value, 1)
  selectedIdx.value = null
  afterRender()
}
function splitDigitalDate() {
  const idx = selectedIdx.value
  if (idx == null) return
  const w = widgets.value[idx]
  if (!(w.type === 'clock' && w.style === 'digital')) return
  w.props = { ...(w.props || {}), showDate: false }
  widgets.value.splice(idx + 1, 0, { type: 'date', props: { label: '', format: 'full' }, x: w.x, y: Math.min(100, w.y + 25), scale: 1 })
  selectedIdx.value = idx + 1
  afterRender()
}

function splitCountdownTitle() {
  const idx = selectedIdx.value
  if (idx == null) return
  const w = widgets.value[idx]
  if (w.type !== 'countdown') return
  const title = (w.props && w.props.title) || ''
  if (!title) return ElMessage.warning('该倒计时没有标题，无法拆分')
  const titleColor = (w.props && w.props.titleColor) || '#fbbf24'
  w.props = { ...(w.props || {}), title: '' }
  widgets.value.splice(idx + 1, 0, {
    type: 'title',
    props: { content: title, color: titleColor, fontSize: 20 },
    x: w.x,
    y: Math.max(5, w.y - 22),
    scale: 1
  })
  selectedIdx.value = idx + 1
  afterRender()
}

function splitNoticeTitle() {
  const idx = selectedIdx.value
  if (idx == null) return
  const w = widgets.value[idx]
  if (w.type !== 'notice') return
  const title = (w.props && w.props.title) || ''
  if (!title) return ElMessage.warning('该通知没有标题，无法拆分')
  const titleColor = (w.props && w.props.titleColor) || '#fbbf24'
  w.props = { ...(w.props || {}), title: '' }
  widgets.value.splice(idx + 1, 0, {
    type: 'title',
    props: { content: title, color: titleColor, fontSize: 20 },
    x: w.x,
    y: Math.max(5, w.y - 22),
    scale: 1
  })
  selectedIdx.value = idx + 1
  afterRender()
}

function updateProp(key, value) {
  if (selectedIdx.value == null) return
  const w = widgets.value[selectedIdx.value]
  if (!w.props) w.props = {}
  w.props[key] = value
  afterRender()
}

function setBackground(c) {
  background.value = c
  afterRender()
}
function setBgImage(url) {
  backgroundImage.value = url || ''
  afterRender()
}
function setBgVideo(url) {
  backgroundVideo.value = url || ''
  afterRender()
}

function afterRender() {
  nextTick(() => { CCRender.update(); CCRender.fetchWeather() })
}

// ===== 拖拽 / 缩放 =====
let dragState = null

function getResizeDir(e, rect, edge) {
  const nearTop = e.clientY - rect.top < edge
  const nearBottom = rect.bottom - e.clientY < edge
  const nearLeft = e.clientX - rect.left < edge
  const nearRight = rect.right - e.clientX < edge
  if (nearTop && nearLeft) return 'nw'
  if (nearTop && nearRight) return 'ne'
  if (nearBottom && nearLeft) return 'sw'
  if (nearBottom && nearRight) return 'se'
  if (nearTop) return 'n'
  if (nearBottom) return 's'
  if (nearLeft) return 'w'
  if (nearRight) return 'e'
  return null
}
function boxesOverlap(a, b) {
  return (a.x - a.hw) < (b.x + b.hw) && (a.x + a.hw) > (b.x - b.hw) &&
         (a.y - a.hh) < (b.y + b.hh) && (a.y + a.hh) > (b.y - b.hh)
}
function widgetBox(idx) {
  const w = widgets.value[idx]
  const el = document.querySelector(`.editor-widget[data-index="${idx}"]`)
  if (!w || !el) return null
  const cs = wrapRef.value.clientWidth / 1920
  const rect = el.getBoundingClientRect()
  return {
    x: w.x, y: w.y,
    hw: Math.min(50, rect.width / (2 * cs) / 1920 * 100),
    hh: Math.min(50, rect.height / (2 * cs) / 510 * 100)
  }
}
function overlapWithOthers(idx, x, y, hw, hh) {
  const me = { x, y, hw, hh }
  for (let i = 0; i < widgets.value.length; i++) {
    if (i === idx) continue
    const box = widgetBox(i)
    if (box && boxesOverlap(me, box)) return true
  }
  return false
}

function onCanvasMouseDown(e) {
  const target = e.target.closest('.editor-widget')
  if (!target) {
    selectedIdx.value = null
    return
  }
  e.preventDefault()
  const idx = +target.dataset.index
  selectWidget(idx)
  const rect = target.getBoundingClientRect()
  const dir = getResizeDir(e, rect, 10)
  const w = widgets.value[idx]
  const { sx: sx0, sy: sy0 } = CCRender.scaleOf(w)
  const cs = wrapRef.value.clientWidth / 1920
  const baseW = Math.max(1, rect.width / sx0)
  const baseH = Math.max(1, rect.height / sy0)

  if (dir) {
    const cxPx = w.x / 100 * 1920
    const cyPx = w.y / 100 * 510
    const hwPx = baseW * sx0 / (2 * cs)
    const hhPx = baseH * sy0 / (2 * cs)
    dragState = {
      type: 'resize', idx, dir, cs,
      left0: cxPx - hwPx, right0: cxPx + hwPx,
      top0: cyPx - hhPx, bottom0: cyPx + hhPx,
      baseWpx: baseW / cs, baseHpx: baseH / cs
    }
    document.addEventListener('mousemove', onResizeMove)
    document.addEventListener('mouseup', onDragUp)
  } else {
    const hw = Math.min(50, (baseW * sx0) / (2 * cs) / 1920 * 100)
    const hh = Math.min(50, (baseH * sy0) / (2 * cs) / 510 * 100)
    dragState = { type: 'move', idx, hw, hh, lastX: w.x, lastY: w.y }
    document.addEventListener('mousemove', onMoveMove)
    document.addEventListener('mouseup', onDragUp)
  }
}

function onMoveMove(e) {
  if (!dragState || dragState.type !== 'move') return
  const rect = wrapRef.value.getBoundingClientRect()
  const s = dragState.cs = dragState.cs || wrapRef.value.clientWidth / 1920
  const px = (e.clientX - rect.left) / s
  const py = (e.clientY - rect.top) / s
  const { hw, hh } = dragState
  const cx = Math.max(hw, Math.min(100 - hw, px / 1920 * 100))
  const cy = Math.max(hh, Math.min(100 - hh, py / 510 * 100))
  const { lastX, lastY } = dragState
  let x = cx, y = cy
  if (!overlapWithOthers(dragState.idx, cx, cy, hw, hh)) { x = cx; y = cy }
  else if (!overlapWithOthers(dragState.idx, cx, lastY, hw, hh)) { x = cx; y = lastY }
  else if (!overlapWithOthers(dragState.idx, lastX, cy, hw, hh)) { x = lastX; y = cy }
  else { x = lastX; y = lastY }
  dragState.lastX = x; dragState.lastY = y
  widgets.value[dragState.idx].x = x
  widgets.value[dragState.idx].y = y
}

function onResizeMove(e) {
  if (!dragState || dragState.type !== 'resize') return
  const st = dragState
  const wrapRect = wrapRef.value.getBoundingClientRect()
  const cs = st.cs
  const mouseX = (e.clientX - wrapRect.left) / cs
  const mouseY = (e.clientY - wrapRect.top) / cs
  const { left0, right0, top0, bottom0, baseWpx, baseHpx } = st
  const dir = st.dir
  let left = left0, right = right0, top = top0, bottom = bottom0

  if (dir === 'e') right = mouseX
  else if (dir === 'w') left = mouseX
  else if (dir === 's') bottom = mouseY
  else if (dir === 'n') top = mouseY
  else {
    const anchorX = dir.includes('w') ? right0 : left0
    const anchorY = dir.includes('n') ? bottom0 : top0
    const k = Math.max(0.2, Math.max(Math.abs(mouseX - anchorX) / baseWpx, Math.abs(mouseY - anchorY) / baseHpx))
    const newW = baseWpx * k, newH = baseHpx * k
    if (dir.includes('w')) { left = anchorX - newW; right = anchorX } else { left = anchorX; right = anchorX + newW }
    if (dir.includes('n')) { top = anchorY - newH; bottom = anchorY } else { top = anchorY; bottom = anchorY + newH }
  }

  left = Math.max(0, Math.min(1920, left)); right = Math.max(0, Math.min(1920, right))
  top = Math.max(0, Math.min(510, top)); bottom = Math.max(0, Math.min(510, bottom))
  if (right <= left) right = left + 1
  if (bottom <= top) bottom = top + 1

  const sx = (right - left) / baseWpx
  const sy = (bottom - top) / baseHpx
  const cx = ((left + right) / 2) / 1920 * 100
  const cy = ((top + bottom) / 2) / 510 * 100

  const w = widgets.value[st.idx]
  w.scaleX = sx; w.scaleY = sy; delete w.scale
  w.x = cx; w.y = cy
}

function onDragUp() {
  dragState = null
  document.removeEventListener('mousemove', onMoveMove)
  document.removeEventListener('mousemove', onResizeMove)
  document.removeEventListener('mouseup', onDragUp)
}

// ===== 保存 =====
async function save() {
  const name = editorName.value.trim()
  if (!name) return ElMessage.warning('请填写模板名称')
  if (widgets.value.length === 0) return ElMessage.warning('请先添加组件')

  const widgetsOut = widgets.value.map(w => {
    const { w: _w, h: _h, scale: _s, ...rest } = w
    const { sx, sy } = CCRender.scaleOf(w)
    return {
      ...rest,
      x: Math.round(w.x * 10) / 10,
      y: Math.round(w.y * 10) / 10,
      scaleX: Math.round(sx * 100) / 100,
      scaleY: Math.round(sy * 100) / 100
    }
  })
  const layoutJson = JSON.stringify({
    background: background.value,
    backgroundImage: backgroundImage.value || undefined,
    backgroundVideo: backgroundVideo.value || undefined,
    backgroundImageFit: backgroundImageFit.value || undefined,
    widgets: widgetsOut
  })

  const isEdit = !!editingTemplateId.value
  const remark = editorRemark.value.trim()
  const r = isEdit
    ? await templateApi.update(editingTemplateId.value, { templateName: name, layoutJson, remark })
    : await templateApi.create({ templateName: name, layoutJson, remark })
  if (r.code === 0) {
    ElMessage.success(isEdit ? '布局已保存' : '模板已创建')
    emit('saved')
  } else {
    ElMessage.error((isEdit ? '保存' : '创建') + '失败：' + r.message)
  }
}

function back() {
  emit('back')
}

// ===== 初始化 =====
async function loadMaterials() {
  const [ir, vr] = await Promise.all([materialApi.list({ type: 'image' }), materialApi.list({ type: 'video' })])
  imageMaterials.value = ir.code === 0 ? (ir.data || []) : []
  videoMaterials.value = vr.code === 0 ? (vr.data || []) : []
}

async function init() {
  loadMaterials()
  if (editingTemplateId.value) {
    const r = await templateApi.get(editingTemplateId.value)
    if (r.code !== 0) { ElMessage.error('模板不存在'); emit('back'); return }
    const t = r.data
    editorName.value = t.templateName
    editorRemark.value = t.remark || ''
    let layout = {}
    try { layout = JSON.parse(t.layoutJson) || {} } catch { layout = {} }
    const ws = layout.widgets || []
    const n = ws.length || 1
    widgets.value = ws.map((w, i) => {
      const hasPos = CCRender.isPercentPos(w)
      return { ...w, x: hasPos ? w.x : (i + 0.5) * (100 / n), y: hasPos ? w.y : 50 }
    })
    setBackground(layout.background || '#000000')
    setBgImage(layout.backgroundImage || '')
    setBgVideo(layout.backgroundVideo || '')
    backgroundImageFit.value = layout.backgroundImageFit || 'cover'
  } else {
    editorName.value = ''
    editorRemark.value = ''
    widgets.value = []
    setBackground('#000000')
  }
  selectedIdx.value = null
  await nextTick()
  measure()
  afterRender()
}

onMounted(() => {
  init()
  window.addEventListener('resize', measure)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', measure)
  document.removeEventListener('mousemove', onMoveMove)
  document.removeEventListener('mousemove', onResizeMove)
  document.removeEventListener('mouseup', onDragUp)
})
</script>

<style scoped>
.editor-layout { display: flex; gap: 18px; align-items: flex-start; }
.editor-main { flex: 1; min-width: 0; }
.editor-side { width: 290px; flex-shrink: 0; }
.editor-tip { color: #6b7280; font-size: 12px; margin-bottom: 8px; }
.editor-toolbar { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px; }
.editor-bgbar { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; font-size: 13px; color: #6b7280; flex-wrap: wrap; }
.bg-swatch { width: 26px; height: 26px; border-radius: 6px; border: 2px solid #cbd5e1; cursor: pointer; padding: 0; }
.bg-swatch.active { border-color: #2563eb; box-shadow: 0 0 0 2px rgba(37, 99, 235, .3); }
.editor-wrap { position: relative; width: 100%; background: v-bind(background); border-radius: 10px; overflow: hidden; margin: 8px 0; }
.editor-bg-layer { position: absolute; left: 0; top: 0; width: 100%; height: 100%; z-index: 0; }
.editor-bg-layer :deep(img), .editor-bg-layer :deep(video) { width: 100%; height: 100%; object-fit: cover; display: block; }
.editor-canvas { position: relative; width: 1920px; height: 510px; transform-origin: 0 0; z-index: 1; }
.editor-widget { position: absolute; cursor: move; user-select: none; }
.editor-widget:hover { outline: 1px dashed rgba(255, 255, 255, .7); }
.editor-widget.selected { outline: 2px solid #2563eb; outline-offset: 2px; }
.props-panel { border: 1px solid #e5e7eb; border-radius: 10px; background: #fff; overflow: hidden; }
.pp-head { padding: 12px 16px; border-bottom: 1px solid #e5e7eb; display: flex; align-items: center; justify-content: space-between; }
.pp-body { padding: 16px; }
.pp-empty { color: #6b7280; font-size: 13px; text-align: center; padding: 32px 16px; line-height: 1.8; }
.prop-row { margin-bottom: 14px; }
.prop-row:last-child { margin-bottom: 0; }
.prop-row > label { display: block; font-size: 12px; color: #6b7280; margin-bottom: 6px; }
.prop-color { display: flex; gap: 8px; align-items: center; }
.prop-color input[type=color] { width: 38px; height: 34px; border: 1px solid #e5e7eb; border-radius: 6px; padding: 2px; cursor: pointer; flex-shrink: 0; }
.prop-range { display: flex; align-items: center; gap: 10px; }
.prop-range .el-slider { flex: 1; }
.prop-range .rv { width: 48px; font-size: 13px; color: #6b7280; text-align: right; }
</style>
