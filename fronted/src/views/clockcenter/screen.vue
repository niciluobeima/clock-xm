<template>
  <div class="screen-root">
    <div class="screen-canvas" ref="canvasRef">
      <div v-if="screenHtml" class="screen-inner" :style="{ transform: 'translate(-50%,-50%) scale(' + scale + ')' }" v-html="screenHtml"></div>
      <div v-else class="screen-wait">
        <div class="wait-ico">🕐</div>
        <div class="wait-txt">{{ missing ? '缺少设备参数：deviceId' : (connected ? '等待平台指令…' : '连接平台中…') }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import CCRender from '@/utils/ccrender'

// 暴露给设备端 App 注入温湿度（485 直连传感器场景）：
// App 侧执行 CCRender.setTempHumidity({temp, humidity, online:true})
if (typeof window !== 'undefined') { window.CCRender = CCRender }

const screenHtml = ref('')
const canvasRef = ref(null)
const scale = ref(1)
const missing = ref(false)
const connected = ref(false)

let deviceId = ''
let deviceSecret = ''
let baseUrl = ''
let timer = null
let heartbeatTimer = null
let upgradeTimer = null
let sensorTimer = null
let currentLayoutJson = null
let ro = null
let wasDisconnected = false   // 标记与平台是否发生过断连，恢复后用于重载背景视频
// 当前显示状态（随心跳上报，管理台实时展示设备在显示什么）
let displayState = { mode: 'template', content: '' }

function measure() {
  const el = canvasRef.value
  if (!el) return
  scale.value = Math.min(el.clientWidth / 1920, el.clientHeight / 510)
}

function readParams() {
  const q = new URLSearchParams(window.location.search)
  const urlId = (q.get('id') || q.get('deviceId') || '').trim()
  const urlSecret = (q.get('s') || q.get('secret') || q.get('deviceSecret') || '').trim()
  const explicit = (q.get('baseUrl') || q.get('server') || '').trim()

  // URL 带了就缓存到本地（首次配置一次，之后 URL 无需再带）
  if (urlId) localStorage.setItem('cc_device_id', urlId)
  if (urlSecret) localStorage.setItem('cc_device_secret', urlSecret)
  if (explicit) localStorage.setItem('cc_base_url', explicit.replace(/\/+$/, ''))

  // 优先 URL，其次本地缓存
  deviceId = urlId || localStorage.getItem('cc_device_id') || ''
  deviceSecret = urlSecret || localStorage.getItem('cc_device_secret') || ''

  const cachedBase = localStorage.getItem('cc_base_url')
  if (explicit) {
    baseUrl = explicit.replace(/\/+$/, '')
  } else if (cachedBase) {
    baseUrl = cachedBase
  } else {
    // 未指定平台地址时，自动用当前访问域名 + 8080（后端端口）
    baseUrl = window.location.protocol + '//' + window.location.hostname + ':8080'
  }
  missing.value = !deviceId
}

// 拉取绑定采集盒的最新温湿度，注入模板组件渲染
async function fetchSensorData() {
  try {
    // 设备端 485 直连有数据时以本地为准（10 秒窗口）：
    // 避免平台残留的采集盒旧数据（online=false）覆盖注入值，造成数值来回闪烁
    if (window.__localSensorAt && Date.now() - window.__localSensorAt < 10000) return
    const res = await fetchWithTimeout(`${baseUrl}/clock/sensor/${deviceId}/latest`, {
      headers: { 'X-Device-Secret': deviceSecret }
    }, 5000)
    const r = await res.json()
    if (r.code !== 200 || !r.data) return
    const d = r.data
    // 平台无有效温湿度时不清空：可能由设备端 485 直连注入（CCRender.setTempHumidity）
    if (d.temp == null && d.humidity == null) return
    CCRender.setTempHumidity({
      temp: d.temp, humidity: d.humidity,
      online: !!(d.bound && d.online)
    })
  } catch (e) { /* 忽略，下次轮询再试 */ }
}

async function heartbeat() {
  try {
    // 顺带上报当前实际亮度（双向同步：平台显示设备真实背光值）+ 当前显示状态
    let brightness = -1
    if (window.DeviceControl && window.DeviceControl.getBrightness) {
      try { brightness = window.DeviceControl.getBrightness() } catch (e) { brightness = -1 }
    }
    const body = {}
    if (brightness >= 0) body.brightness = brightness
    body.displayMode = displayState.mode || 'template'
    body.displayContent = String(displayState.content || '').slice(0, 200)
    await fetchWithTimeout(`${baseUrl}/clock/device/${deviceId}/heartbeat`, {
      method: 'POST',
      headers: { 'X-Device-Secret': deviceSecret, 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    }, 5000)
  } catch (e) { /* 心跳失败静默忽略，下次轮询再试 */ }
}

async function poll() {
  // 看门狗保活：只要 JS 轮询循环还在跑就报活。
  // 放在 try 外 = 后端挂了/网络断了也算"页面活着"（内容继续显示），
  // 只有页面真卡死（JS 循环停止）才会触发设备端重载。
  if (window.Watchdog && window.Watchdog.reportAlive) {
    try { window.Watchdog.reportAlive() } catch (e) { /* 忽略 */ }
  }
  try {
    const res = await fetchWithTimeout(`${baseUrl}/clock/command/poll`, {
      headers: { 'X-Device-Id': deviceId, 'X-Device-Secret': deviceSecret }
    }, 8000)
    const r = await res.json()
    if (r.code !== 200) return
    connected.value = true
    // 从断连状态恢复：断网会导致背景视频流中断，恢复后需主动重载播放
    if (wasDisconnected) {
      wasDisconnected = false
      reloadBackgroundVideo()
    }
    const commands = r.data || []
    for (const c of commands) await handleCommand(c)
  } catch (e) {
    wasDisconnected = true
  }
}

// 重载背景视频（断线重连后恢复播放）。仅当前模板含背景视频时生效。
// 显示交给 loadeddata/canplay 事件，加载成功才可见，避免闪占位
function reloadBackgroundVideo() {
  try {
    const video = document.querySelector('.screen-inner video')
    if (!video) return
    video.load()
    const p = video.play()
    if (p && p.catch) p.catch(() => {})
  } catch (e) { /* 忽略 */ }
}

// 给背景视频绑定 error 兜底：加载失败（断网等）后保持隐藏 + 延迟重试，
// 加载成功（可播放）后才恢复显示，避免重试期间闪视频占位标志
function attachVideoRecovery() {
  const video = document.querySelector('.screen-inner video')
  if (!video) return
  video.addEventListener('error', () => {
    video.style.display = 'none'   // 失败即隐藏，背景色兜底
    setTimeout(() => {
      try {
        video.load()               // 隐藏状态下静默重试加载
        const p = video.play()
        if (p && p.catch) p.catch(() => {})
      } catch (e) { /* 忽略 */ }
    }, 5000)
  })
  // 真正可播放时才显示（loadeddata 也可能先于 error 触发，双保险）
  const show = () => { video.style.display = '' }
  video.addEventListener('loadeddata', show)
  video.addEventListener('canplay', show)
}

// 启动时拉取设备当前应显示的模板（刷新/重启后恢复显示）
async function fetchCurrentTemplate() {
  try {
    const res = await fetchWithTimeout(`${baseUrl}/clock/device/${deviceId}/current-template`, {
      headers: { 'X-Device-Secret': deviceSecret }
    }, 5000)
    const r = await res.json()
    if (r.code === 200 && r.data && r.data.layoutJson) {
      render(r.data.layoutJson)
      return
    }
    // 平台返回异常 → 用本地缓存兜底
    renderFromCache()
  } catch (e) {
    // 平台不可达 → 用本地缓存兜底（保持最后显示的内容，时钟照常走）
    renderFromCache()
  }
}

/** 带超时的 fetch（平台不可达时避免请求挂起堆积）。 */
function fetchWithTimeout(url, options, ms) {
  const ctrl = new AbortController()
  const t = setTimeout(() => ctrl.abort(), ms)
  return fetch(url, Object.assign({}, options, { signal: ctrl.signal })).finally(() => clearTimeout(t))
}

async function handleCommand(c) {
  if (c.action === 'switch_template') {
    const layoutJson = c.params && c.params.layoutJson
    if (layoutJson) {
      render(layoutJson)
      await ack(c.commandId, 0, '模板已切换')
    } else {
      await ack(c.commandId, 40000, '缺少布局数据')
    }
  } else if (c.action === 'send_notice') {
    const content = (c.params && c.params.content) || ''
    const noticeFontSize = Number((c.params && c.params.fontSize) || 0)
    if (content) {
      screenHtml.value = CCRender.renderNotice('实时广播', content, noticeFontSize)
      nextTick(measure)
      displayState = { mode: 'notice', content: content }
      await ack(c.commandId, 0, '广播已显示')
    } else {
      await ack(c.commandId, 40000, '内容为空')
    }
  } else if (c.action === 'stop_notice') {
    // 只停广播：当前在显示广播才恢复模板；显示倒计时不受影响
    if (displayState.mode === 'notice') {
      displayState = { mode: 'template', content: '' }
      if (currentLayoutJson) render(currentLayoutJson)
      await ack(c.commandId, 0, '已停止广播')
    } else {
      await ack(c.commandId, 0, '当前无广播（未做改动）')
    }
  } else if (c.action === 'stop_countdown') {
    // 只停倒计时：当前在显示倒计时才恢复模板；显示广播不受影响
    if (displayState.mode === 'countdown') {
      displayState = { mode: 'template', content: '' }
      if (currentLayoutJson) render(currentLayoutJson)
      await ack(c.commandId, 0, '已停止倒计时')
    } else {
      await ack(c.commandId, 0, '当前无倒计时（未做改动）')
    }
  } else if (c.action === 'set_brightness') {
    const p = c.params || {}
    const raw = p.level != null ? p.level : p.brightness
    const level = Number(raw)
    if (raw == null || isNaN(level)) {
      await ack(c.commandId, 40000, '缺少亮度值')
    } else {
      const { hwOk, actual, detail } = applyBrightness(level)
      const suffix = detail ? ' ' + detail : ''
      await ack(c.commandId, 0, '亮度已调至 ' + actual + '%（' + (hwOk ? '硬件背光' : '软件模拟') + '）' + suffix, { brightness: actual })
    }
  } else if (c.action === 'reboot') {
    // 先回执，再触发重启（recreate 会销毁 WebView，fetch 需在重启前完成）
    await ack(c.commandId, 0, '重启中')
    if (window.DeviceControl && window.DeviceControl.reboot) {
      window.DeviceControl.reboot()
    }
  } else if (c.action === 'power_off') {
    // 先回执，再休眠（黑屏）
    await ack(c.commandId, 0, '已休眠')
    if (window.DeviceControl && window.DeviceControl.powerOff) {
      window.DeviceControl.powerOff()
    }
  } else if (c.action === 'power_on') {
    // 先回执，再开机（恢复显示）
    await ack(c.commandId, 0, '已开机')
    if (window.DeviceControl && window.DeviceControl.powerOn) {
      window.DeviceControl.powerOn()
    }
  } else if (c.action === 'open_settings') {
    // 打开系统设置页（Kiosk 锁死后远程进设置的通道）
    if (window.DeviceControl && window.DeviceControl.openSettings) {
      const r = window.DeviceControl.openSettings()
      await ack(c.commandId, 0, r && String(r).indexOf('ok:') === 0 ? '已打开系统设置' : (r || '已执行'))
    } else {
      await ack(c.commandId, 40000, '设备不支持打开设置')
    }
  } else if (c.action === 'open_config') {
    // 打开接入配置页（在线/离线模式切换通道）
    if (window.DeviceControl && window.DeviceControl.openConfig) {
      const r = window.DeviceControl.openConfig()
      await ack(c.commandId, 0, r && String(r).indexOf('ok:') === 0 ? '已打开配置页' : (r || '已执行'))
    } else {
      await ack(c.commandId, 40000, '设备不支持打开配置页')
    }
  } else if (c.action === 'set_time') {
    // 校时：调用设备端 NTP 对时，把详细结果回执给平台
    if (window.DeviceControl && window.DeviceControl.setTime) {
      try {
        const result = window.DeviceControl.setTime()
        await ack(c.commandId, 0, '校时: ' + result)
      } catch (e) {
        await ack(c.commandId, 40000, '校时异常: ' + (e && e.message ? e.message : e))
      }
    } else {
      await ack(c.commandId, 40000, '设备不支持校时')
    }
  } else if (c.action === 'set_countdown') {
    // 倒计时：全屏显示倒计时（覆盖当前模板）
    const targetTime = (c.params && c.params.targetTime) || ''
    if (targetTime) {
      const title = (c.params && c.params.title) || ''
      const titleFontSize = Number((c.params && c.params.titleFontSize) || 0)
      screenHtml.value = CCRender.renderCountdown(title, targetTime, titleFontSize)
      nextTick(measure)
      displayState = { mode: 'countdown', content: (title ? title + ' ' : '') + targetTime }
      await ack(c.commandId, 0, '倒计时已显示')
    } else {
      await ack(c.commandId, 40000, '缺少目标时间')
    }
  } else if (c.action === 'shell') {
    // 远程执行 root 命令（诊断/运维用），输出作为回执返回
    const cmdStr = (c.params && c.params.cmd) || ''
    if (!cmdStr) {
      await ack(c.commandId, 40000, '缺少命令')
    } else if (window.DeviceControl && window.DeviceControl.execShell) {
      try {
        const result = window.DeviceControl.execShell(cmdStr)
        await ack(c.commandId, 0, result)
      } catch (e) {
        await ack(c.commandId, 40000, '执行异常: ' + (e && e.message ? e.message : e))
      }
    } else {
      await ack(c.commandId, 40000, '设备不支持远程命令')
    }
  } else if (c.action === 'screenshot') {
    // 远程截图：截屏 → 上传平台 → 回执带 URL
    try {
      if (!(window.DeviceControl && window.DeviceControl.screenshot)) {
        await ack(c.commandId, 40000, '设备不支持截图')
        return
      }
      const b64 = window.DeviceControl.screenshot()
      if (!b64 || String(b64).indexOf('fail:') === 0) {
        await ack(c.commandId, 40000, '截图失败: ' + (b64 || '未知'))
        return
      }
      const res = await fetch(`${baseUrl}/clock/device/${deviceId}/screenshot`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-Device-Secret': deviceSecret },
        body: JSON.stringify({ image: b64 })
      })
      const r = await res.json()
      if (r.code === 200 && r.data && r.data.url) {
        await ack(c.commandId, 0, '截图成功: ' + r.data.url)
      } else {
        await ack(c.commandId, 40000, '截图上传失败: ' + (r.msg || r.message))
      }
    } catch (e) {
      await ack(c.commandId, 40000, '截图异常: ' + (e && e.message ? e.message : e))
    }
  } else {
    await ack(c.commandId, 0, 'ok')
  }
}

async function ack(commandId, errorCode, message, extra) {
  try {
    await fetch(`${baseUrl}/clock/command/${commandId}/ack`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Device-Id': deviceId, 'X-Device-Secret': deviceSecret },
      body: JSON.stringify({ status: errorCode === 0 ? 'acked' : 'failed', errorCode, message, ...(extra || {}) })
    })
  } catch (e) { /* 忽略 */ }
}

// ===== 静默升级 =====
let upgrading = false

// 回执升级任务状态（running / done / failed），附带结果消息
async function ackUpgrade(taskId, status, message) {
  try {
    await fetch(`${baseUrl}/clock/firmware/task/${taskId}/ack`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Device-Id': deviceId, 'X-Device-Secret': deviceSecret },
      body: JSON.stringify({ status, message })
    })
  } catch (e) { /* 忽略 */ }
}

// 检查并执行升级任务：拉取 pending 任务 → 下载 → 先回执成功 → 独立 shell 安装并重启
async function checkUpgrade() {
  if (upgrading || !deviceId) return
  try {
    const res = await fetchWithTimeout(`${baseUrl}/clock/firmware/device/${deviceId}/pending-upgrade`, {
      headers: { 'X-Device-Secret': deviceSecret }
    }, 5000)
    const r = await res.json()
    if (r.code !== 200 || !r.data) return
    const taskId = r.data.taskId
    const fileUrl = r.data.fileUrl
    if (!taskId || !fileUrl) return
    upgrading = true
    await ackUpgrade(taskId, 'running', '开始下载')
    if (!(window.DeviceControl && window.DeviceControl.downloadApk)) {
      await ackUpgrade(taskId, 'failed', '设备不支持升级')
      upgrading = false
      return
    }
    const fullUrl = fileUrl.startsWith('http') ? fileUrl : baseUrl + fileUrl
    const dl = window.DeviceControl.downloadApk(fullUrl)
    if (!dl || String(dl).indexOf('ok:') !== 0) {
      await ackUpgrade(taskId, 'failed', dl ? String(dl) : '下载失败')
      upgrading = false
      return
    }
    // 下载成功：先回执 done（安装会杀掉当前进程，之后的代码不会再执行）
    await ackUpgrade(taskId, 'done', '安装成功，即将重启')
    if (window.DeviceControl && window.DeviceControl.installAndReboot) {
      window.DeviceControl.installAndReboot()
    }
    upgrading = false
  } catch (e) { /* 忽略 */ }
}

function render(layoutJson) {
  currentLayoutJson = layoutJson
  screenHtml.value = CCRender.renderLayout(layoutJson)
  displayState = { mode: 'template', content: '' }
  // 模板本地缓存：页面重载/设备重启 + 平台不可达时，用最后一次模板渲染，避免黑屏
  try {
    localStorage.setItem('cc_layout_cache', typeof layoutJson === 'string' ? layoutJson : JSON.stringify(layoutJson))
  } catch (e) { /* 忽略 */ }
  nextTick(() => { CCRender.update(); CCRender.fetchWeather(); attachVideoRecovery() })
}

/** 读取本地缓存的模板并渲染（平台不可达时的兜底显示）。 */
function renderFromCache() {
  try {
    const raw = localStorage.getItem('cc_layout_cache')
    if (raw) {
      render(typeof raw === 'string' && raw.trim().startsWith('{') ? JSON.parse(raw) : raw)
      return true
    }
  } catch (e) { /* 忽略 */ }
  return false
}

// 亮度调节：优先硬件背光（root 写 sysfs），失败回退 CSS filter: brightness() 模拟
// 返回实际亮度百分比（硬件成功时读回真实值，失败时等于请求值）
function applyBrightness(level) {
  const v = Math.max(0, Math.min(100, Math.round(Number(level) || 100)))
  let hwOk = false
  let actual = v
  let detail = ''
  if (window.DeviceControl && window.DeviceControl.setBrightness) {
    try {
      const r = window.DeviceControl.setBrightness(v)
      detail = String(r || '')
      hwOk = detail.indexOf('ok:') === 0
      if (hwOk) {
        // 从 "ok:节点=x 亮度=50%" 解析实际百分比
        const m = detail.match(/亮度=(\d+)%/)
        if (m) actual = Number(m[1])
      }
    } catch (e) { hwOk = false }
  }
  // 硬件生效则清掉 CSS 模拟，否则用 CSS 兜底
  document.documentElement.style.filter = hwOk ? '' : (v < 100 ? `brightness(${(v / 100).toFixed(2)})` : '')
  localStorage.setItem('cc_brightness', String(v))
  return { hwOk, actual, detail }
}

// 禁用右键菜单，防止右键复制
function preventContextMenu(e) {
  e.preventDefault()
}

onMounted(() => {
  readParams()
  const savedBrightness = localStorage.getItem('cc_brightness')
  if (savedBrightness) applyBrightness(Number(savedBrightness))
  measure()
  if (typeof ResizeObserver !== 'undefined' && canvasRef.value) {
    ro = new ResizeObserver(measure)
    ro.observe(canvasRef.value)
  }
  window.addEventListener('resize', measure)
  document.addEventListener('contextmenu', preventContextMenu)
  if (deviceId) {
    fetchCurrentTemplate()
    heartbeat()
    heartbeatTimer = setInterval(heartbeat, 3000)
    poll()
    timer = setInterval(poll, 1000)
    fetchSensorData()
    sensorTimer = setInterval(fetchSensorData, 1000)
    checkUpgrade()
    upgradeTimer = setInterval(checkUpgrade, 30000)
  }
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  if (heartbeatTimer) clearInterval(heartbeatTimer)
  if (upgradeTimer) clearInterval(upgradeTimer)
  if (sensorTimer) clearInterval(sensorTimer)
  if (ro) ro.disconnect()
  window.removeEventListener('resize', measure)
  document.removeEventListener('contextmenu', preventContextMenu)
})
</script>

<style scoped>
.screen-root {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: #000; overflow: hidden;
  /* 禁止选中/复制文本（user-select 会继承到 v-html 渲染的内容） */
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
  cursor: default;
}
.screen-canvas { position: absolute; top: 0; left: 0; right: 0; bottom: 0; overflow: hidden; }
.screen-inner {
  position: absolute; left: 50%; top: 50%;
  transform-origin: center center;
  width: 1920px; height: 510px;
}
/* 禁止拖拽渲染内容里的图片（v-html 注入，需用 :deep 穿透） */
.screen-root :deep(img) { -webkit-user-drag: none; user-drag: none; }
.screen-wait {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  color: #334155;
}
.wait-ico { font-size: 48px; }
.wait-txt { margin-top: 12px; font-size: 15px; }
</style>
