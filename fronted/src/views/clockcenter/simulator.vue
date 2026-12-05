<template>
  <div class="sim-wrap">
    <el-card shadow="never" class="cc-card">
      <template #header>设备连接</template>
      <el-form :inline="true">
        <el-form-item label="设备 ID">
          <el-input v-model="deviceId" placeholder="CLK-SZ-LCD-000001" style="width: 220px" />
        </el-form-item>
        <el-form-item label="设备密钥（可选）">
          <el-input v-model="deviceSecret" placeholder="已取消密钥校验，可不填" style="width: 260px" />
        </el-form-item>
        <el-form-item label="平台地址">
          <el-input v-model="baseUrl" placeholder="http://localhost:8080" style="width: 200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="connect">连接并开始轮询</el-button>
          <el-button type="danger" @click="disconnect">断开</el-button>
          <el-tag :type="connected ? 'success' : 'info'">{{ connected ? '已连接' : '未连接' }}</el-tag>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>LCD 屏幕（模拟显示）</template>
      <div class="screen" ref="screenRef">
        <div v-if="screenHtml" class="screen-inner" :style="{ transform: 'scale(' + scale + ')' }" v-html="screenHtml"></div>
        <div v-else class="screen-empty">
          <div style="font-size:40px">🕐</div>
          <div style="margin-top:8px">等待命令…</div>
          <div style="font-size:12px;margin-top:4px;color:#94a3b8">在管理台给这台设备下发"切换模板"命令</div>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="cc-card">
      <template #header>运行日志</template>
      <div class="log" ref="logRef">
        <div v-for="(line, i) in logs" :key="i" class="line">
          <span class="t">[{{ line.time }}]</span>
          <span :class="line.cls">{{ line.msg }}</span>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import CCRender from '@/utils/ccrender'

const deviceId = ref('')
const deviceSecret = ref('')
const baseUrl = ref('http://localhost:8080')
const connected = ref(false)
const screenHtml = ref('')
const logs = ref([])
const screenRef = ref(null)
const logRef = ref(null)
const scale = ref(0.5)

let timer = null
let currentLayoutJson = null
let ro = null

function log(msg, cls = '') {
  const time = new Date().toLocaleTimeString()
  logs.value.push({ time, msg, cls })
  nextTick(() => {
    if (logRef.value) logRef.value.scrollTop = logRef.value.scrollHeight
  })
}

function measure() {
  const el = screenRef.value
  if (!el) return
  scale.value = el.clientWidth / 1920
}

function connect() {
  const id = deviceId.value.trim()
  const secret = deviceSecret.value.trim()
  const url = baseUrl.value.trim().replace(/\/+$/, '')
  if (!id) return log('请填写设备 ID', 'err')
  if (!/^[\x00-\x7F]+$/.test(id)) {
    deviceId.value = id.replace(/[^\x00-\x7F]/g, '')
    return log('设备 ID 只能包含英文字母和数字，已自动去掉中文/全角字符，请重新点连接', 'err')
  }
  if (secret && !/^[\x00-\x7F]+$/.test(secret)) {
    deviceSecret.value = secret.replace(/[^\x00-\x7F]/g, '')
    return log('设备密钥只能包含英文字母和数字，已自动去掉中文/全角字符，请重新点连接', 'err')
  }
  baseUrl.value = url || 'http://localhost:8080'
  deviceId.value = id
  deviceSecret.value = secret
  connected.value = true
  log(`设备 ${id} 已连接，平台 ${baseUrl.value}，每 3 秒轮询一次`)
  fetchCurrentTemplate()
  poll()
  timer = setInterval(poll, 3000)
}

function disconnect() {
  if (timer) clearInterval(timer)
  timer = null
  connected.value = false
  log('已断开')
}

async function heartbeat() {
  try {
    await fetch(`${baseUrl.value}/clock/device/${deviceId.value}/heartbeat`, {
      method: 'POST',
      headers: { 'X-Device-Secret': deviceSecret.value }
    })
  } catch (e) { /* 心跳失败忽略 */ }
}

async function poll() {
  try {
    heartbeat()
    const res = await fetch(`${baseUrl.value}/clock/command/poll`, {
      headers: { 'X-Device-Id': deviceId.value, 'X-Device-Secret': deviceSecret.value }
    })
    const r = await res.json()
    if (r.code !== 200) { log(`轮询失败：${r.msg || r.message || ('HTTP ' + res.status)}`, 'err'); return }
    const commands = r.data || []
    for (const c of commands) await handleCommand(c)
  } catch (e) { log('轮询异常：' + e.message, 'err') }
}

// 连接后先拉取设备当前模板，立即渲染显示（不必等新命令）
async function fetchCurrentTemplate() {
  try {
    const res = await fetch(`${baseUrl.value}/clock/device/${deviceId.value}/current-template`, {
      headers: { 'X-Device-Secret': deviceSecret.value }
    })
    const r = await res.json()
    if (r.code === 200 && r.data && r.data.layoutJson) {
      render(r.data.layoutJson)
      log('已恢复设备当前模板', 'ok')
    }
  } catch (e) { /* 忽略 */ }
}

const ACTION_LABELS = { switch_template: '切换模板', set_brightness: '调亮度', set_time: '校时', power_on: '开机', power_off: '休眠', reboot: '重启', send_notice: '发通知', stop_notice: '停止广播', set_countdown: '倒计时' }

async function handleCommand(c) {
  log(`收到命令 ${c.commandId} 动作=${ACTION_LABELS[c.action] || c.action}`)
  if (c.action === 'switch_template') {
    const layoutJson = c.params && c.params.layoutJson
    if (layoutJson) {
      render(layoutJson)
      log(`切换模板：${c.params.templateId}`, 'ok')
      await ack(c.commandId, 0, '模板已切换')
    } else {
      log('命令缺少 layoutJson', 'warn')
      await ack(c.commandId, 40000, '缺少布局数据')
    }
  } else if (c.action === 'send_notice') {
    const content = (c.params && c.params.content) || ''
    if (content) {
      showNotice(content)
      log(`显示广播：${content}（等待停止广播）`, 'ok')
      await ack(c.commandId, 0, '广播已显示')
    } else {
      log('广播内容为空', 'warn')
      await ack(c.commandId, 40000, '内容为空')
    }
  } else if (c.action === 'stop_notice') {
    if (currentLayoutJson) {
      render(currentLayoutJson)
      log('停止广播，已恢复原模板', 'ok')
    } else {
      log('停止广播（当前无模板）', 'warn')
    }
    await ack(c.commandId, 0, '已停止广播')
  } else if (c.action === 'set_countdown') {
    const targetTime = (c.params && c.params.targetTime) || ''
    if (targetTime) {
      const title = (c.params && c.params.title) || ''
      screenHtml.value = CCRender.renderCountdown(title, targetTime)
      nextTick(() => { CCRender.update(); measure() })
      log(`显示倒计时：${title || '（无标题）'} 目标=${targetTime}`, 'ok')
      await ack(c.commandId, 0, '倒计时已显示')
    } else {
      log('命令缺少目标时间', 'warn')
      await ack(c.commandId, 40000, '缺少目标时间')
    }
  } else {
    log(`执行动作 ${ACTION_LABELS[c.action] || c.action}（模拟器仅展示日志）`, 'warn')
    await ack(c.commandId, 0, 'ok')
  }
}

async function ack(commandId, errorCode, message) {
  try {
    const res = await fetch(`${baseUrl.value}/clock/command/${commandId}/ack`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Device-Id': deviceId.value, 'X-Device-Secret': deviceSecret.value },
      body: JSON.stringify({ status: errorCode === 0 ? 'acked' : 'failed', errorCode, message })
    })
    const r = await res.json()
    log(`回执 ${commandId}：${r.code === 200 ? '成功' : (r.msg || r.message)}`, r.code === 200 ? 'ok' : 'err')
  } catch (e) { log('回执异常：' + e.message, 'err') }
}

function render(layoutJson) {
  currentLayoutJson = layoutJson
  screenHtml.value = CCRender.renderLayout(layoutJson)
  nextTick(() => { CCRender.update(); CCRender.fetchWeather(); measure() })
}

function showNotice(content) {
  screenHtml.value = CCRender.renderNotice('实时广播', content)
  nextTick(measure)
}

onMounted(() => {
  if (typeof ResizeObserver !== 'undefined' && screenRef.value) {
    ro = new ResizeObserver(measure)
    ro.observe(screenRef.value)
  }
  measure()
})
onBeforeUnmount(() => {
  disconnect()
  if (ro) ro.disconnect()
})
</script>

<style scoped>
.cc-card { margin-bottom: 16px; }
.sim-wrap { max-width: 900px; margin: 0 auto; }
.screen {
  background: #000; border: 8px solid #1f2937; border-radius: 10px; aspect-ratio: 1920/510;
  position: relative; overflow: hidden; width: 100%;
}
.screen-inner { position: absolute; left: 0; top: 0; transform-origin: top left; width: 1920px; height: 510px; }
.screen-empty { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #334155; }
.log { background: #000; border: 1px solid #1f2937; border-radius: 8px; padding: 12px; height: 220px; overflow-y: auto; font-family: Consolas, monospace; font-size: 12px; }
.log .line { margin-bottom: 4px; word-break: break-all; }
.log .t { color: #64748b; }
.log .ok { color: #4ade80; }
.log .warn { color: #fbbf24; }
.log .err { color: #f87171; }
</style>
