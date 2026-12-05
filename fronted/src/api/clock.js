import axios from 'axios'
import { getToken } from '@/utils/auth'

// ClockCenter 融入若依后的 axios 实例：baseURL 指向 /clock（由 vite 代理到后端）
// 鉴权使用若依 JWT（Admin-Token Cookie），管理端已改用若依登录。
const service = axios.create({
  baseURL: '/clock',
  timeout: 20000
})

// 请求拦截：携带若依 JWT
service.interceptors.request.use(config => {
  const token = getToken()
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

// 响应拦截：把若依 AjaxResult {code:200,msg,data} 统一转成页面兼容的 {code:0,message,data}
service.interceptors.response.use(res => {
  const body = res.data
  if (body && body.code === 200) {
    return { code: 0, message: body.msg || 'success', data: body.data }
  }
  return { code: body ? body.code : 1, message: (body && body.msg) || '操作失败', data: null }
}, err => {
  const status = err.response && err.response.status
  if (status === 401) {
    // 若依登录态失效，跳回登录页
    window.location.href = '/index'
  }
  return { code: 1, message: '网络错误', data: null }
})

// ===== 设备 =====
export const deviceApi = {
  register: (data) => service.post('/device/register', data),
  list: (params) => service.get('/device/list', { params }),
  get: (id) => service.get('/device/' + id),
  update: (id, data) => service.put('/device/' + id, data),
  remove: (id) => service.delete('/device/' + id),
  resetSecret: (id) => service.put('/device/' + id + '/reset-secret'),
  getPowerSchedule: (id) => service.get('/device/' + id + '/power-schedule'),
  savePowerSchedule: (id, data) => service.put('/device/' + id + '/power-schedule', data)
}

// ===== 设备分组 =====
export const groupApi = {
  list: () => service.get('/group/list'),
  create: (data) => service.post('/group', data),
  update: (id, data) => service.put('/group/' + id, data),
  remove: (id) => service.delete('/group/' + id),
  assignDevice: (data) => service.put('/group/device', data)
}

// ===== 模板 =====
export const templateApi = {
  create: (data) => service.post('/template', data),
  list: () => service.get('/template/list'),
  get: (id) => service.get('/template/' + id),
  update: (id, data) => service.put('/template/' + id, data),
  remove: (id) => service.delete('/template/' + id),
  usage: (id) => service.get('/template/' + id + '/usage')
}

// ===== 命令 =====
export const commandApi = {
  create: (data) => service.post('/command', data),
  batch: (data) => service.post('/command/batch', data),
  list: (params) => service.get('/command/list', { params }),
  get: (id) => service.get('/command/' + id),
  remove: (id) => service.delete('/command/' + id),
  removeAll: () => service.delete('/command/clean')
}

// ===== 节目单 =====
export const playlistApi = {
  list: () => service.get('/playlist/list'),
  create: (data) => service.post('/playlist', data),
  update: (id, data) => service.put('/playlist/' + id, data),
  toggle: (id, enabled) => service.put('/playlist/' + id + '/toggle', { enabled }),
  remove: (id) => service.delete('/playlist/' + id)
}

// ===== 告警 =====
export const alarmApi = {
  list: (params) => service.get('/alarm/list', { params }),
  create: (data) => service.post('/alarm', data),
  handle: (id) => service.put('/alarm/' + id + '/handle'),
  remove: (id) => service.delete('/alarm/' + id),
  removeAll: () => service.delete('/alarm/clean')
}

// ===== 广播 =====
export const broadcastApi = {
  send: (data) => service.post('/broadcast', data),
  stop: (data) => service.post('/broadcast/stop', data),
  countdown: (data) => service.post('/broadcast/countdown', data),
  stopCountdown: (data) => service.post('/broadcast/stop-countdown', data)
}

// ===== 温湿度采集盒 =====
export const sensorApi = {
  list: () => service.get('/sensor/list'),
  add: (data) => service.post('/sensor', data),
  update: (sensorId, data) => service.put('/sensor/' + sensorId, data),
  remove: (sensorIds) => service.delete('/sensor/' + sensorIds),
  bindDevice: (sensorId, deviceId) => service.put('/sensor/' + sensorId + '/bind', { deviceId }),
  unbindDevice: (sensorId, deviceId) => service.put('/sensor/' + sensorId + '/unbind', { deviceId })
}

// ===== 场景 =====
export const sceneApi = {
  list: () => service.get('/scene/list'),
  create: (data) => service.post('/scene', data),
  update: (id, data) => service.put('/scene/' + id, data),
  remove: (id) => service.delete('/scene/' + id),
  apply: (id) => service.post('/scene/' + id + '/apply'),
  exit: () => service.post('/scene/exit')
}

// ===== 素材 =====
export const materialApi = {
  list: (params) => service.get('/material/list', { params }),
  create: (data) => service.post('/material', data),
  remove: (id) => service.delete('/material/' + id),
  upload: (formData) => service.post('/material/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } })
}

// ===== 固件 =====
export const firmwareApi = {
  list: () => service.get('/firmware/list'),
  create: (data) => service.post('/firmware', data),
  remove: (id) => service.delete('/firmware/' + id),
  upload: (formData) => service.post('/firmware/upload', formData, { headers: { 'Content-Type': 'multipart/form-data' } }),
  upgrade: (data) => service.post('/firmware/upgrade', data),
  listUpgrade: (params) => service.get('/firmware/upgrade/list', { params }),
  removeTask: (id) => service.delete('/firmware/task/' + id)
}

// ===== 系统 =====
export const systemApi = {
  timesync: () => service.get('/system/timesync'),
  updateTimesync: (data) => service.put('/system/timesync', data),
  weather: (city) => service.get('/system/weather', { params: { city } }),
  weatherConfig: () => service.get('/system/weather-config'),
  updateWeatherConfig: (data) => service.put('/system/weather-config', data)
}

// ===== 仪表盘 =====
export const dashboardApi = {
  stats: () => service.get('/dashboard/stats')
}

export default service
