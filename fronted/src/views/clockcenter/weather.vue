<template>
  <div class="weather-service">
    <!-- 顶部：当前天气 + 温度趋势 -->
    <div class="ws-top">
      <!-- 实时天气大卡片 -->
      <div class="weather-hero" :style="{ background: heroGradient }">
        <div class="wh-icon">{{ weatherIcon(preview && preview.weather) }}</div>
        <div class="wh-info">
          <div class="wh-city">{{ preview ? preview.city : '正在获取天气…' }}</div>
          <div class="wh-desc">{{ preview ? preview.weather : '请稍候' }}</div>
          <div class="wh-meta">
            <span v-if="preview && preview.humidity !== undefined && preview.humidity !== '--'" class="wh-humidity">💧 湿度 {{ preview.humidity }}%</span>
            <span v-if="updatedAt" class="wh-time">更新于 {{ updatedAt }}</span>
          </div>
        </div>
        <div class="wh-temp">
          <span class="wh-temp-num">{{ preview ? preview.temperature : '--' }}</span>
          <span class="wh-temp-unit">C</span>
        </div>
      </div>

      <!-- 温度趋势图 -->
      <div v-if="preview && preview.forecast && preview.forecast.length" class="trend-card">
        <div class="trend-title">🌡️ 温度趋势</div>
        <div ref="tempChart" class="trend-chart"></div>
      </div>
    </div>

    <!-- 近三天预报 -->
    <div v-if="preview && preview.forecast && preview.forecast.length" class="forecast-row">
      <div v-for="(d, i) in preview.forecast" :key="d.date" class="forecast-card" :style="{ background: cardGradient(d.weather) }">
        <div class="fc-day">{{ dayLabel(i) }}</div>
        <div class="fc-icon">{{ weatherIcon(d.weather) }}</div>
        <div class="fc-weather">{{ d.weather }}</div>
        <div class="fc-range">{{ d.low }}° ~ {{ d.high }}°</div>
      </div>
    </div>

    <!-- 配置 + 城市选择 两列 -->
    <div class="ws-grid">
      <el-card shadow="never" class="ws-card">
        <template #header>
          <span class="ws-title">⚙️ 天气服务配置</span>
        </template>
        <el-form label-width="110px">
          <el-form-item label="地点获取方式">
            <el-radio-group v-model="config.locationMode">
              <el-radio value="manual">手动指定城市</el-radio>
              <el-radio value="auto">自动定位</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="默认城市" v-if="config.locationMode === 'manual'">
            <el-input v-model="config.defaultCity" placeholder="例如：深圳" style="width: 200px" />
          </el-form-item>
          <el-form-item label="当前位置" v-else>
            <el-button size="small" @click="locate">获取当前位置</el-button>
            <span v-if="locating" class="ws-tip">定位中…</span>
            <span v-else-if="locatedCity" class="ws-tip">已定位：{{ locatedCity }}</span>
            <span v-else class="ws-tip">点击定位</span>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="save">保存配置</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card shadow="never" class="ws-card">
        <template #header>
          <span class="ws-title">🏙️ 城市选择</span>
        </template>
        <el-select v-model="selectedCity" filterable clearable placeholder="搜索或选择城市" style="width: 100%; margin-bottom: 16px" @change="onCitySelect">
          <el-option-group v-for="g in cityGroups" :key="g.province" :label="g.province">
            <el-option v-for="c in g.cities" :key="c" :label="c" :value="c" />
          </el-option-group>
        </el-select>
        <div class="hot-label">热门城市</div>
        <div class="city-grid">
          <span v-for="c in hotCities" :key="c" class="city-tag" @click="queryWeather(c)">{{ c }}</span>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { systemApi } from '@/api/clock'

const config = ref({ defaultCity: '深圳', locationMode: 'manual' })
const preview = ref(null)
const locating = ref(false)
const locatedCity = ref('')
const selectedCity = ref('')
const updatedAt = ref('')

const tempChart = ref(null)
let trendChart = null

const hotCities = ['北京', '上海', '广州', '深圳', '杭州', '成都', '重庆', '武汉', '西安', '南京', '天津', '苏州']

const cityGroups = [
  { province: '直辖市', cities: ['北京', '上海', '天津', '重庆'] },
  { province: '河北', cities: ['石家庄', '唐山', '保定', '邯郸', '秦皇岛'] },
  { province: '山西', cities: ['太原'] },
  { province: '内蒙古', cities: ['呼和浩特', '包头'] },
  { province: '辽宁', cities: ['沈阳', '大连'] },
  { province: '吉林', cities: ['长春', '吉林'] },
  { province: '黑龙江', cities: ['哈尔滨', '大庆'] },
  { province: '江苏', cities: ['南京', '苏州', '无锡', '常州', '南通', '徐州', '扬州', '盐城', '镇江', '泰州', '连云港', '淮安'] },
  { province: '浙江', cities: ['杭州', '宁波', '温州', '嘉兴', '绍兴', '金华', '台州', '湖州', '衢州', '丽水'] },
  { province: '安徽', cities: ['合肥', '芜湖', '蚌埠', '安庆'] },
  { province: '福建', cities: ['福州', '厦门', '泉州', '漳州', '莆田'] },
  { province: '江西', cities: ['南昌', '九江', '赣州', '上饶', '景德镇'] },
  { province: '山东', cities: ['济南', '青岛', '烟台', '潍坊', '淄博', '济宁', '临沂', '威海', '日照'] },
  { province: '河南', cities: ['郑州', '洛阳', '南阳', '新乡', '开封'] },
  { province: '湖北', cities: ['武汉', '宜昌', '襄阳', '荆州', '黄石', '十堰'] },
  { province: '湖南', cities: ['长沙', '株洲', '湘潭', '岳阳', '常德', '衡阳', '郴州'] },
  { province: '广东', cities: ['广州', '深圳', '佛山', '东莞', '珠海', '中山', '惠州', '汕头', '湛江', '江门'] },
  { province: '广西', cities: ['南宁', '柳州', '桂林'] },
  { province: '海南', cities: ['海口', '三亚'] },
  { province: '四川', cities: ['成都', '绵阳', '宜宾', '泸州'] },
  { province: '贵州', cities: ['贵阳', '遵义'] },
  { province: '云南', cities: ['昆明'] },
  { province: '西藏', cities: ['拉萨'] },
  { province: '陕西', cities: ['西安', '咸阳', '宝鸡'] },
  { province: '甘肃', cities: ['兰州'] },
  { province: '青海', cities: ['西宁'] },
  { province: '宁夏', cities: ['银川'] },
  { province: '新疆', cities: ['乌鲁木齐'] },
  { province: '港澳台', cities: ['香港', '澳门', '台北'] }
]

const WEATHER_ICONS = {
  '晴': '☀️', '多云': '⛅', '阴': '☁️', '雾': '🌫️', '雨': '🌧️', '雪': '❄️', '阵雨': '🌧️', '雷暴': '⛈️'
}

const WEATHER_GRADIENTS = {
  '晴': 'linear-gradient(135deg, #f59e0b, #fbbf24 55%, #fcd34d)',
  '多云': 'linear-gradient(135deg, #3b82f6, #60a5fa 55%, #93c5fd)',
  '阴': 'linear-gradient(135deg, #64748b, #94a3b8 55%, #cbd5e1)',
  '雾': 'linear-gradient(135deg, #94a3b8, #cbd5e1)',
  '雨': 'linear-gradient(135deg, #1e40af, #2563eb 55%, #3b82f6)',
  '雪': 'linear-gradient(135deg, #60a5fa, #93c5fd 55%, #bfdbfe)',
  '阵雨': 'linear-gradient(135deg, #1d4ed8, #3b82f6 55%, #60a5fa)',
  '雷暴': 'linear-gradient(135deg, #334155, #475569 55%, #64748b)'
}

function weatherIcon(text) {
  return WEATHER_ICONS[text] || '🌡️'
}

function dayLabel(i) {
  return ['今天', '明天', '后天'][i] || ''
}

const heroGradient = computed(() => {
  const w = preview.value && preview.value.weather
  return WEATHER_GRADIENTS[w] || 'linear-gradient(135deg, #3b82f6, #60a5fa)'
})

function cardGradient(w) {
  return WEATHER_GRADIENTS[w] || 'linear-gradient(135deg, #3b82f6, #60a5fa)'
}

function renderTrend() {
  const f = (preview.value && preview.value.forecast) || []
  if (!f.length || !tempChart.value) return
  const days = f.map((d, i) => dayLabel(i))
  const highs = f.map(d => d.high)
  const lows = f.map(d => d.low)
  const ws = f.map(d => d.weather)
  const min = Math.min(...lows) - 2
  const max = Math.max(...highs) + 2

  if (trendChart) trendChart.dispose()
  trendChart = echarts.init(tempChart.value)

  trendChart.setOption({
    tooltip: {
      trigger: 'axis',
      formatter: (p) => {
        const i = p[0].dataIndex
        return `${days[i]} · ${ws[i]}<br/>最高 ${highs[i]}° / 最低 ${lows[i]}°`
      }
    },
    legend: { top: 0, right: 0, icon: 'roundRect', itemWidth: 14, itemHeight: 8, textStyle: { color: '#6b7280', fontSize: 12 } },
    grid: { left: 42, right: 18, top: 34, bottom: 28 },
    xAxis: {
      type: 'category', data: days, boundaryGap: true,
      axisTick: { show: false }, axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisLabel: { color: '#6b7280', fontSize: 12 }
    },
    yAxis: {
      type: 'value', min, max,
      axisLabel: { formatter: '{value}°', color: '#9ca3af', fontSize: 12 },
      splitLine: { lineStyle: { color: '#f0f0f0' } }
    },
    series: [
      {
        name: '最高温', type: 'line', data: highs, smooth: true,
        symbol: 'circle', symbolSize: 8,
        lineStyle: { color: '#f59e0b', width: 3 },
        itemStyle: { color: '#f59e0b', borderColor: '#fff', borderWidth: 2 },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(245,158,11,0.35)' }, { offset: 1, color: 'rgba(245,158,11,0.02)' }]) },
        label: { show: true, formatter: '{c}°', color: '#f59e0b', fontWeight: 600, fontSize: 12, position: 'top' }
      },
      {
        name: '最低温', type: 'line', data: lows, smooth: true,
        symbol: 'circle', symbolSize: 8,
        lineStyle: { color: '#3b82f6', width: 3 },
        itemStyle: { color: '#3b82f6', borderColor: '#fff', borderWidth: 2 },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [{ offset: 0, color: 'rgba(59,130,246,0.35)' }, { offset: 1, color: 'rgba(59,130,246,0.02)' }]) },
        label: { show: true, formatter: '{c}°', color: '#3b82f6', fontWeight: 600, fontSize: 12, position: 'bottom' }
      }
    ]
  })
}

function onResize() {
  if (trendChart) trendChart.resize()
}

async function loadConfig() {
  const r = await systemApi.weatherConfig()
  if (r.code === 0) {
    config.value = { ...config.value, ...r.data }
  }
  queryWeather(config.value.defaultCity)
}

async function save() {
  const r = await systemApi.updateWeatherConfig({
    defaultCity: config.value.defaultCity,
    locationMode: config.value.locationMode
  })
  if (r.code === 0) {
    ElMessage.success('天气配置已保存')
    config.value = { ...config.value, ...r.data }
    queryWeather(config.value.defaultCity)
  } else {
    ElMessage.error('保存失败：' + r.message)
  }
}

async function queryWeather(city) {
  const c = (city || '').trim()
  if (!c) return
  const r = await systemApi.weather(c)
  if (r.code === 0) {
    preview.value = r.data
    const d = new Date()
    updatedAt.value = d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
    await nextTick()
    renderTrend()
  } else {
    preview.value = null
    ElMessage.error('查询失败：' + r.message)
  }
}

function onCitySelect(city) {
  if (city) queryWeather(city)
}

async function locate() {
  if (!navigator.geolocation) {
    ElMessage.warning('当前浏览器不支持定位')
    return
  }
  locating.value = true
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      const { latitude, longitude } = pos.coords
      try {
        const res = await fetch(`https://nominatim.openstreetmap.org/reverse?lat=${latitude}&lon=${longitude}&format=json&zoom=10&accept-language=zh`)
        const data = await res.json()
        const city = (data.address && (data.address.city || data.address.town || data.address.county)) || ''
        if (city) {
          locatedCity.value = city
          config.value.defaultCity = city
          ElMessage.success('已定位：' + city)
        } else {
          ElMessage.warning('定位成功但无法解析城市，请手动填写')
        }
      } catch (e) {
        ElMessage.warning('反向解析城市失败，请手动填写城市')
      } finally {
        locating.value = false
      }
    },
    () => {
      locating.value = false
      ElMessage.error('定位失败（可能被浏览器拒绝，或非 HTTPS 环境）')
    }
  )
}

onMounted(() => {
  window.addEventListener('resize', onResize)
  loadConfig()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  if (trendChart) trendChart.dispose()
})
</script>

<style scoped>
.weather-service { display: flex; flex-direction: column; gap: 16px; }

/* 顶部：当前天气 + 趋势图 */
.ws-top { display: grid; grid-template-columns: 1fr 1.15fr; gap: 16px; align-items: stretch; }

/* 天气大卡片 */
.weather-hero {
  position: relative; overflow: hidden;
  display: flex; align-items: center; gap: 24px;
  color: #fff; border-radius: 16px; padding: 32px 34px;
  box-shadow: 0 10px 28px rgba(0, 0, 0, 0.18);
  transition: background 0.5s;
}
.weather-hero::after {
  content: ''; position: absolute; right: -60px; top: -60px;
  width: 220px; height: 220px; border-radius: 50%;
  background: rgba(255, 255, 255, 0.12); pointer-events: none;
}
.wh-icon { font-size: 76px; line-height: 1; filter: drop-shadow(0 4px 8px rgba(0,0,0,0.25)); z-index: 1; }
.wh-info { flex: 1; z-index: 1; min-width: 0; }
.wh-city { font-size: 26px; font-weight: 700; letter-spacing: 1px; }
.wh-desc { font-size: 15px; opacity: 0.92; margin-top: 10px; }
.wh-meta { display: flex; align-items: center; flex-wrap: wrap; gap: 14px; margin-top: 12px; }
.wh-humidity { font-size: 13px; opacity: 0.92; }
.wh-time { font-size: 12px; opacity: 0.7; }
.wh-temp { display: flex; align-items: flex-start; z-index: 1; }
.wh-temp-num { font-size: 64px; font-weight: 700; line-height: 1; font-family: Consolas, monospace; }
.wh-temp-unit { font-size: 26px; font-weight: 600; margin-top: 6px; margin-left: 2px; opacity: 0.85; }

/* 温度趋势图卡片 */
.trend-card {
  background: #fff; border: 1px solid #f0f0f0; border-radius: 16px;
  padding: 18px 20px; display: flex; flex-direction: column;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
}
.trend-title { font-size: 15px; font-weight: 600; color: #303133; margin-bottom: 6px; }
.trend-chart { flex: 1; width: 100%; min-height: 220px; }

/* 近三天预报 */
.forecast-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.forecast-card {
  border-radius: 14px;
  padding: 18px; text-align: center; color: #fff;
  display: flex; flex-direction: column; align-items: center; gap: 4px;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.15);
  transition: transform 0.2s, box-shadow 0.2s;
}
.forecast-card:hover { transform: translateY(-3px); box-shadow: 0 10px 24px rgba(0, 0, 0, 0.22); }
.fc-day { font-size: 14px; color: rgba(255, 255, 255, 0.85); font-weight: 600; }
.fc-icon { font-size: 38px; line-height: 1; margin: 4px 0; filter: drop-shadow(0 3px 6px rgba(0,0,0,0.2)); }
.fc-weather { font-size: 13px; color: rgba(255, 255, 255, 0.9); }
.fc-range { font-size: 15px; font-weight: 700; color: #fff; margin-top: 4px; }

/* 两列布局 */
.ws-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; align-items: start; }
.ws-card { border-radius: 12px; }
.ws-card :deep(.el-card__header) { padding: 14px 20px; border-bottom: 1px solid #f0f0f0; }
.ws-card :deep(.el-card__body) { padding: 20px; }
.ws-title { font-size: 15px; font-weight: 600; }
.ws-tip { font-size: 12px; color: #909399; margin-left: 10px; }

.hot-label { font-size: 13px; color: #6b7280; margin-bottom: 12px; }
.city-grid { display: flex; flex-wrap: wrap; gap: 10px; }
.city-tag {
  display: inline-block; padding: 5px 14px;
  background: #f5f7fa; color: #606266;
  border-radius: 16px; font-size: 13px; cursor: pointer;
  transition: all 0.2s;
}
.city-tag:hover { background: #ecf5ff; color: #2563eb; transform: translateY(-1px); }
.city-tag:active { transform: translateY(0); }

@media (max-width: 900px) {
  .ws-top { grid-template-columns: 1fr; }
  .ws-grid { grid-template-columns: 1fr; }
  .weather-hero { flex-wrap: wrap; padding: 24px; }
  .wh-temp-num { font-size: 48px; }
  .wh-temp-unit { font-size: 22px; }
  .forecast-row { gap: 10px; }
  .forecast-card { padding: 14px 8px; }
  .fc-icon { font-size: 30px; }
}
</style>
