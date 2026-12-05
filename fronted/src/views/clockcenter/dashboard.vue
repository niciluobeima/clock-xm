<template>
  <div class="dash">
    <!-- 顶部欢迎横幅 -->
    <div class="hero">
      <div class="hero-left">
        <div class="hero-title">欢迎使用时钟管理系统</div>
        <div class="hero-sub">全场景通用的时钟解决方案</div>
      </div>
      <div class="hero-right">
        <div class="hero-clock">{{ timeStr }}</div>
        <div class="hero-date">{{ dateStr }}</div>
      </div>
    </div>

    <!-- 核心统计卡片 -->
    <div class="stat-grid">
      <div class="stat-card" style="--c:#3b82f6">
        <div class="stat-icon">📟</div>
        <div class="stat-main">
          <div class="stat-num">{{ s.deviceTotal }}</div>
          <div class="stat-label">设备总数</div>
        </div>
        <div class="stat-sub">
          <span class="dot on"></span>在线 {{ s.deviceOnline }}
          <span class="dot off"></span>离线 {{ s.deviceOffline }}
        </div>
      </div>
      <div class="stat-card" style="--c:#8b5cf6">
        <div class="stat-icon">📋</div>
        <div class="stat-main">
          <div class="stat-num">{{ s.commandTotal }}</div>
          <div class="stat-label">命令总数</div>
        </div>
        <div class="stat-sub">
          <span class="dot warn"></span>待回执 {{ s.commandPending }}
        </div>
      </div>
      <div class="stat-card" style="--c:#ef4444">
        <div class="stat-icon">🔔</div>
        <div class="stat-main">
          <div class="stat-num">{{ s.alarmTotal }}</div>
          <div class="stat-label">告警总数</div>
        </div>
        <div class="stat-sub">
          <span class="dot warn"></span>未处理 {{ s.alarmUnhandled }}
        </div>
      </div>
      <div class="stat-card" style="--c:#10b981">
        <div class="stat-icon">🖥️</div>
        <div class="stat-main">
          <div class="stat-num">{{ s.templateTotal }}</div>
          <div class="stat-label">显示模板</div>
        </div>
        <div class="stat-sub">
          场景 {{ s.sceneTotal }} · 素材 {{ s.materialTotal }} · 固件 {{ s.firmwareTotal }}
        </div>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="chart-grid">
      <div class="panel">
        <div class="panel-head"><span class="panel-title">设备在线率</span></div>
        <div ref="onlineChart" class="chart"></div>
      </div>
      <div class="panel">
        <div class="panel-head"><span class="panel-title">命令状态</span></div>
        <div ref="commandChart" class="chart"></div>
      </div>
      <div class="panel">
        <div class="panel-head"><span class="panel-title">告警级别分布</span></div>
        <div ref="alarmChart" class="chart"></div>
      </div>
    </div>

    <!-- 快捷菜单 -->
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">快捷菜单</span>
        <span class="panel-tip">常用功能快速访问入口</span>
      </div>
      <div class="quick-grid">
        <div v-for="q in quicks" :key="q.path" class="quick-item" @click="go(q.path)">
          <span class="quick-icon">{{ q.icon }}</span>
          <span class="quick-name">{{ q.name }}</span>
        </div>
      </div>
    </div>

    <!-- 告警列表 -->
    <div class="panel">
      <div class="panel-head">
        <span class="panel-title">最新告警</span>
        <span class="panel-tip">设备异常情况的统计与处理</span>
        <span class="panel-more" @click="go('/clock/alarm')">查看全部 ›</span>
      </div>
      <div class="alarm-list">
        <div v-if="!alarms.length" class="alarm-empty">暂无告警</div>
        <div v-for="a in alarms" :key="a.alarmId" class="alarm-item">
          <span class="alarm-time">{{ (a.createdAt || '').slice(5, 16) }}</span>
          <span class="alarm-tag" :class="'lv-' + (a.level || 'info')">{{ levelText(a.level) }}</span>
          <span class="alarm-device">{{ a.deviceId }}</span>
          <span class="alarm-msg">{{ a.message }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { dashboardApi, alarmApi } from '@/api/clock'

const router = useRouter()

const s = ref({
  deviceTotal: 0, deviceOnline: 0, deviceOffline: 0,
  commandTotal: 0, commandPending: 0,
  alarmTotal: 0, alarmUnhandled: 0,
  templateTotal: 0, sceneTotal: 0, materialTotal: 0, firmwareTotal: 0
})
const alarms = ref([])
const timeStr = ref('')
const dateStr = ref('')

const onlineChart = ref(null)
const commandChart = ref(null)
const alarmChart = ref(null)
let charts = []

const quicks = [
  { icon: '📟', name: '设备列表', path: '/clock/device' },
  { icon: '📋', name: '命令下发', path: '/clock/command' },
  { icon: '📢', name: '实时广播', path: '/clock/broadcast' },
  { icon: '🖥️', name: '模板管理', path: '/clock/template' }
]

const onlineRate = computed(() => s.value.deviceTotal ? Math.round(s.value.deviceOnline / s.value.deviceTotal * 100) : 0)
const commandDone = computed(() => Math.max(0, s.value.commandTotal - s.value.commandPending))

const levelCount = computed(() => {
  const c = { info: 0, warn: 0, error: 0 }
  alarms.value.forEach(a => { const l = a.level || 'info'; if (c[l] != null) c[l]++ })
  return c
})

function levelText(l) {
  return ({ info: '提示', warn: '警告', error: '严重' })[l] || l || '提示'
}

function go(path) {
  router.push(path)
}

function tick() {
  const n = new Date()
  const p = (x) => String(x).padStart(2, '0')
  timeStr.value = `${n.getFullYear()}-${p(n.getMonth() + 1)}-${p(n.getDate())} ${p(n.getHours())}:${p(n.getMinutes())}:${p(n.getSeconds())}`
  dateStr.value = '星期' + '日一二三四五六'[n.getDay()]
}

async function load() {
  const r = await dashboardApi.stats()
  if (r.code === 0) Object.assign(s.value, r.data)
  const ar = await alarmApi.list({ limit: 100 })
  if (ar.code === 0) alarms.value = ar.data || []
}

function renderCharts() {
  // 设备在线率：仪表盘图
  const oc = echarts.init(onlineChart.value)
  oc.setOption({
    series: [{
      type: 'gauge', startAngle: 210, endAngle: -30, min: 0, max: 100,
      radius: '95%', center: ['50%', '58%'],
      progress: { show: true, width: 14, roundCap: true },
      axisLine: { lineStyle: { width: 14 } },
      axisTick: { show: false }, splitLine: { show: false }, axisLabel: { show: false },
      pointer: { show: false },
      title: { show: true, offsetCenter: [0, '30%'], fontSize: 13, color: '#9ca3af' },
      detail: { valueAnimation: true, formatter: '{value}%', fontSize: 28, fontWeight: 700, offsetCenter: [0, '-8%'], color: '#2563eb' },
      data: [{ value: onlineRate.value, name: '设备在线率' }]
    }]
  })

  // 命令状态：环形图
  const cc = echarts.init(commandChart.value)
  cc.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6b7280', fontSize: 12 } },
    color: ['#f59e0b', '#10b981'],
    series: [{
      type: 'pie', radius: ['50%', '70%'], center: ['50%', '45%'],
      label: { show: false }, itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      data: [
        { value: s.value.commandPending, name: '待回执' },
        { value: commandDone.value, name: '已回执' }
      ]
    }]
  })

  // 告警级别分布：环形图
  const ac = echarts.init(alarmChart.value)
  ac.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, icon: 'circle', textStyle: { color: '#6b7280', fontSize: 12 } },
    color: ['#3b82f6', '#f59e0b', '#ef4444'],
    series: [{
      type: 'pie', radius: ['50%', '70%'], center: ['50%', '45%'],
      label: { show: false }, itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      data: [
        { value: levelCount.value.info, name: '提示' },
        { value: levelCount.value.warn, name: '警告' },
        { value: levelCount.value.error, name: '严重' }
      ]
    }]
  })

  charts = [oc, cc, ac]
}

function resizeCharts() {
  charts.forEach(c => c && c.resize())
}

let timer = null
onMounted(() => {
  tick()
  timer = setInterval(tick, 1000)
  load().then(() => renderCharts())
  window.addEventListener('resize', resizeCharts)
})
onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', resizeCharts)
  charts.forEach(c => c && c.dispose())
})
</script>

<style scoped>
.dash { display: flex; flex-direction: column; gap: 16px; }

/* 顶部横幅 */
.hero {
  display: flex; justify-content: space-between; align-items: center;
  background: #fff;
  color: #1f2937; border-radius: 14px; padding: 26px 30px;
  border: 1px solid #eef2f7; box-shadow: 0 2px 10px rgba(0,0,0,0.04);
}
.hero-title { font-size: 24px; font-weight: 700; letter-spacing: 1px; }
.hero-sub { font-size: 13px; color: #6b7280; margin-top: 8px; }
.hero-right { text-align: right; }
.hero-clock { font-size: 28px; font-weight: 700; font-family: Consolas, monospace; color: #2563eb; }
.hero-date { font-size: 13px; color: #6b7280; margin-top: 4px; }

/* 统计卡片 */
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.stat-card {
  position: relative; background: #fff; border-radius: 12px; padding: 18px 20px;
  border: 1px solid #eef2f7; box-shadow: 0 2px 10px rgba(0,0,0,0.04);
  overflow: hidden; transition: transform 0.2s, box-shadow 0.2s;
}
.stat-card::before {
  content: ''; position: absolute; left: 0; top: 0; bottom: 0; width: 4px;
  background: var(--c);
}
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 8px 20px rgba(0,0,0,0.1); }
.stat-icon { position: absolute; right: 16px; top: 14px; font-size: 40px; opacity: 0.15; }
.stat-num { font-size: 32px; font-weight: 700; color: var(--c); line-height: 1; }
.stat-label { color: #6b7280; font-size: 13px; margin-top: 6px; }
.stat-sub { font-size: 12px; color: #9ca3af; margin-top: 10px; display: flex; align-items: center; gap: 6px; }

.dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; background: #d1d5db; }
.dot.on { background: #10b981; }
.dot.off { background: #d1d5db; }
.dot.warn { background: #f59e0b; }

/* 图表区 */
.chart-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.chart { height: 260px; }

/* 面板 */
.panel { background: #fff; border-radius: 12px; border: 1px solid #eef2f7; box-shadow: 0 2px 10px rgba(0,0,0,0.04); padding: 18px 20px; }
.panel-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 8px; }
.panel-title { font-size: 16px; font-weight: 600; }
.panel-tip { font-size: 12px; color: #9ca3af; flex: 1; }
.panel-more { font-size: 13px; color: #2563eb; cursor: pointer; }
.panel-more:hover { text-decoration: underline; }

/* 快捷菜单 */
.quick-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.quick-item {
  display: flex; align-items: center; gap: 12px; padding: 16px;
  border: 1px solid #eef2f7; border-radius: 10px; cursor: pointer;
  transition: all 0.2s;
}
.quick-item:hover { border-color: #2563eb; background: #eff6ff; transform: translateY(-2px); }
.quick-icon { font-size: 26px; }
.quick-name { font-size: 14px; font-weight: 500; color: #374151; }

/* 告警列表 */
.alarm-list { min-width: 0; }
.alarm-empty { color: #9ca3af; text-align: center; padding: 30px 0; }
.alarm-item {
  display: flex; align-items: center; gap: 12px; padding: 9px 4px;
  border-bottom: 1px solid #f3f4f6; font-size: 13px;
}
.alarm-item:last-child { border-bottom: none; }
.alarm-time { color: #9ca3af; font-family: Consolas, monospace; flex-shrink: 0; }
.alarm-tag { flex-shrink: 0; font-size: 11px; padding: 2px 8px; border-radius: 4px; }
.lv-info { background: #eff6ff; color: #2563eb; }
.lv-warn { background: #fffbeb; color: #d97706; }
.lv-error { background: #fef2f2; color: #dc2626; }
.alarm-device { color: #374151; font-weight: 500; flex-shrink: 0; }
.alarm-msg { color: #6b7280; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

@media (max-width: 900px) {
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
  .chart-grid { grid-template-columns: 1fr; }
  .quick-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
