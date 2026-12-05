// ============================================================
// ClockCenter 共享模板渲染器（Vue 版，移植自 wwwroot/renderer.js）
// 管理台与设备模拟器共用这一份，保证"预览效果"和"屏幕显示"完全一致。
// 使用方式：import CCRender from '@/utils/ccrender'
//   CCRender.renderLayout(layoutJson) 返回 HTML
//   CCRender.update() / CCRender.fetchWeather() 驱动时钟/倒计时/天气
// ============================================================

const CCRender = (function () {
  // 背景色白名单校验（只允许 hex，防注入）
  function safeBg(bg) {
    return (typeof bg === 'string' && /^#[0-9a-fA-F]{3,8}$/.test(bg)) ? bg : "#000000";
  }
  // 组件颜色校验（hex 或常见颜色关键字，防注入）
  function safeColor(c, fallback) {
    if (typeof c === 'string' && /^#[0-9a-fA-F]{3,8}$/.test(c)) return c;
    if (typeof c === 'string' && /^[a-zA-Z]{3,20}$/.test(c)) return c;
    return fallback;
  }
  function num(v, def) {
    const n = Number(v);
    return isFinite(n) ? n : def;
  }
  function fmt1(v) {
    const n = Number(v);
    return isFinite(n) ? n.toFixed(1) : "--";
  }
  function escAttr(s) {
    return String(s == null ? "" : s).replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
  }

  function renderLayout(layoutJson) {
    let data = {};
    try { data = JSON.parse(layoutJson); } catch { data = {}; }
    const widgets = data.widgets || [];
    const bg = safeBg(data.background);
    const bgImage = typeof data.backgroundImage === 'string' ? data.backgroundImage.trim() : "";
    const bgVideo = typeof data.backgroundVideo === 'string' ? data.backgroundVideo.trim() : "";
    const bgImageFit = (data.backgroundImageFit === "contain" || data.backgroundImageFit === "fill") ? data.backgroundImageFit : "cover";
    let bgLayer = "";
    if (bgVideo) {
      bgLayer = `<video src="${escAttr(bgVideo)}" autoplay muted loop playsinline style="position:absolute;left:0;top:0;width:100%;height:100%;object-fit:cover;z-index:0;background:${bg}" onerror="this.style.display='none'"></video>`;
    } else if (bgImage) {
      bgLayer = `<img src="${escAttr(bgImage)}" style="position:absolute;left:0;top:0;width:100%;height:100%;object-fit:${bgImageFit};z-index:0">`;
    }
    if (!widgets.length) {
      return (bgImage || bgVideo)
        ? `<div style="position:relative;width:1920px;height:510px;overflow:hidden;background:${bg}">${bgLayer}</div>`
        : '<div style="color:#64748b">空模板</div>';
    }
    if (widgets.every(isPercentPos)) {
      return `<div class="cc-canvas" style="position:relative;width:1920px;height:510px;overflow:hidden;background:${bg}">
        ${bgLayer}
        ${widgets.map(w => {
          const { sx, sy } = scaleOf(w);
          return `<div style="position:absolute;left:${w.x}%;top:${w.y}%;transform:translate(-50%,-50%) scale(${sx},${sy});z-index:1">${renderWidget(w)}</div>`;
        }).join("")}
      </div>`;
    }
    return `<div style="position:relative;background:${bg};padding:16px">${bgLayer}${widgets.map(w => renderWidget(w)).join("")}</div>`;
  }

  function scaleOf(w) {
    const sx = typeof w.scaleX === 'number' ? w.scaleX : (typeof w.scale === 'number' ? w.scale : 1);
    const sy = typeof w.scaleY === 'number' ? w.scaleY : (typeof w.scale === 'number' ? w.scale : 1);
    return { sx, sy };
  }

  function isPercentPos(w) {
    if (typeof w.x !== 'number' || typeof w.y !== 'number') return false;
    if (w.x < 0 || w.x > 100 || w.y < 0 || w.y > 100) return false;
    const pixelScale = (typeof w.w === 'number' && w.w > 100) || (typeof w.h === 'number' && w.h > 100);
    return !pixelScale;
  }

  function renderWidget(w) {
    switch (w.type) {
      case "clock": return w.style === "pointer" ? pointerClock(w) : digitalClock(w);
      case "flipclock": return flipClockWidget(w.props || {});
      case "weather": return weatherWidget(w.props || {});
      case "date": return dateWidget(w.props || {});
      case "countdown": return countdownWidget(w.props || {});
      case "notice": return noticeWidget(w.props || {});
      case "text": return textWidget(w.props || {});
      case "title": return titleWidget(w.props || {});
      case "body": return bodyWidget(w.props || {});
      case "temperature": return temperatureWidget(w.props || {});
      case "humidity": return humidityWidget(w.props || {});
      default: return `<div style="color:#64748b;font-size:12px">未知组件 ${w.type}</div>`;
    }
  }

  const NUMERALS = {
    arabic: ['12','1','2','3','4','5','6','7','8','9','10','11'],
    roman:  ['XII','I','II','III','IV','V','VI','VII','VIII','IX','X','XI']
  };
  function pointerClock(w) {
    const p = w.props || {};
    const showSecond = p.showSecond !== false;
    const size = num(p.size, 260);
    const face = safeColor(p.face, "#ffffff");
    const rim = safeColor(p.rim, "#334155");
    const hand = safeColor(p.hand, "#1e293b");
    const secColor = safeColor(p.second, "#dc2626");
    const numeralType = p.numeral || "arabic";
    let numeralMarkup = "";
    if (numeralType === "dots") {
      numeralMarkup = Array.from({length:12}, (_, i) => {
        const a = i * 30 * Math.PI / 180;
        const x = (100 + 72 * Math.sin(a)).toFixed(1);
        const y = (100 - 72 * Math.cos(a)).toFixed(1);
        return `<circle cx="${x}" cy="${y}" r="3" fill="${hand}"/>`;
      }).join("");
    } else if (numeralType === "arabic" || numeralType === "roman") {
      numeralMarkup = Array.from({length:12}, (_, i) => {
        const a = i * 30 * Math.PI / 180;
        const x = (100 + 72 * Math.sin(a)).toFixed(1);
        const y = (100 - 72 * Math.cos(a)).toFixed(1);
        return `<text x="${x}" y="${y}" text-anchor="middle" dominant-baseline="central" font-size="16" font-weight="600" fill="${hand}" font-family="Arial">${NUMERALS[numeralType][i]}</text>`;
      }).join("");
    }
    return `<svg class="cc-pointer" width="${size}" height="${size}" viewBox="0 0 200 200" style="background:${face};border-radius:50%;box-shadow:0 4px 16px rgba(0,0,0,.4)">
      <circle cx="100" cy="100" r="96" fill="${face}" stroke="${rim}" stroke-width="3"/>
      ${Array.from({length:60},(_,i)=>{const a=i*6*Math.PI/180;const major=i%5===0;const x1=100+(major?82:89)*Math.sin(a),y1=100-(major?82:89)*Math.cos(a),x2=100+94*Math.sin(a),y2=100-94*Math.cos(a);return `<line x1="${x1.toFixed(1)}" y1="${y1.toFixed(1)}" x2="${x2.toFixed(1)}" y2="${y2.toFixed(1)}" stroke="${hand}" stroke-width="${major?3:1.5}"/>`;}).join("")}
      ${numeralMarkup}
      <line class="h-hand" x1="100" y1="100" x2="100" y2="52" stroke="${hand}" stroke-width="7" stroke-linecap="round"/>
      <line class="m-hand" x1="100" y1="100" x2="100" y2="30" stroke="${hand}" stroke-width="4" stroke-linecap="round"/>
      ${showSecond?'<line class="s-hand" x1="100" y1="112" x2="100" y2="22" stroke="'+secColor+'" stroke-width="2" stroke-linecap="round"/>':''}
      <circle cx="100" cy="100" r="6" fill="${secColor}"/>
    </svg>`;
  }

  function digitalClock(w) {
    const p = w.props || {};
    const color = safeColor(p.color, "#ffffff");
    return `<div style="text-align:center">
      <div class="cc-time" style="font-family:Consolas,monospace;font-size:${num(p.fontSize,80)}px;color:${color};font-weight:600;letter-spacing:4px">00:00:00</div>
      ${p.showDate!==false?'<div class="cc-date" style="color:#94a3b8;font-size:20px;margin-top:6px"></div>':''}
    </div>`;
  }

  function flipClockWidget(p) {
    const color = safeColor(p.color, "#ffffff");
    const card = safeColor(p.card, "#1a1a1a");
    const hinge = "rgba(0,0,0,0.6)";
    const showSecond = p.showSecond !== false;
    const digits = showSecond ? 6 : 4;
    const fs = num(p.fontSize, 96);
    const w = Math.round(fs * 0.7);
    const h = Math.round(fs * 1.2);
    const r = 4;
    let html = `<div class="cc-flip" style="display:inline-flex;align-items:center">`;
    for (let i = 0; i < digits; i++) {
      if (i > 0 && i % 2 === 0) {
        html += `<span class="cc-flip-colon" style="color:${color};font-size:${fs}px;font-weight:700;font-family:Consolas,monospace;margin:0 3px">:</span>`;
      }
      html += `<span class="cc-flip-digit" style="position:relative;display:inline-block;width:${w}px;height:${h}px;font-size:${fs}px;font-weight:700;font-family:Consolas,monospace;color:${color};perspective:${h * 3}px;margin:0 3px">`
        + `<span class="cc-flip-top" style="position:absolute;left:0;top:0;width:100%;height:50%;overflow:hidden;background:${card};border-radius:${r}px ${r}px 0 0;box-shadow:0 1px 0 ${hinge}"><span class="cc-flip-top-v" style="display:flex;align-items:center;justify-content:center;width:100%;height:${h}px;line-height:${h}px">0</span></span>`
        + `<span class="cc-flip-bottom" style="position:absolute;left:0;bottom:0;width:100%;height:50%;overflow:hidden;background:${card};border-radius:0 0 ${r}px ${r}px"><span class="cc-flip-bottom-v" style="display:flex;align-items:center;justify-content:center;width:100%;height:${h}px;line-height:${h}px;transform:translateY(-50%)">0</span></span>`
        + `<span class="cc-flip-fold" style="position:absolute;left:0;top:0;width:100%;height:50%;overflow:hidden;background:${card};border-radius:${r}px ${r}px 0 0;transform-origin:50% 100%;backface-visibility:hidden;opacity:0"><span class="cc-flip-fold-v" style="display:flex;align-items:center;justify-content:center;width:100%;height:${h}px;line-height:${h}px">0</span></span>`
        + `</span>`;
    }
    html += `</div>`;
    return html;
  }

  function weatherWidget(p) {
    const city = p.city || "深圳";
    const tempColor = safeColor(p.color, "#ffffff");
    const cityColor = safeColor(p.cityColor, "#ffffff");
    const statusColor = safeColor(p.statusColor, "#ffffff");
    const cityFontSize = num(p.cityFontSize, 18);
    const statusFontSize = num(p.statusFontSize, 18);
    return `<div class="cc-weather" data-city="${String(city).replace(/"/g, "&quot;")}" style="display:flex;align-items:center;gap:14px">
      <span class="cc-weather-icon" style="font-size:64px">🌡️</span>
      <div><div class="cc-weather-temp" style="font-size:44px;font-weight:600;color:${tempColor}">--°</div>
      <div class="cc-weather-desc">
        <span class="cc-weather-city" style="color:${cityColor};font-size:${cityFontSize}px">${city}</span>
        <span class="cc-weather-sep" style="color:${statusColor};font-size:${statusFontSize}px"> · </span>
        <span class="cc-weather-status" style="color:${statusColor};font-size:${statusFontSize}px">加载中…</span>
      </div></div>
    </div>`;
  }

  const weatherCache = {};
  function weatherCode(code) {
    if (code === 0) return { text: "晴", icon: "☀️" };
    if (code <= 2) return { text: "多云", icon: "⛅" };
    if (code === 3) return { text: "阴", icon: "☁️" };
    if (code <= 48) return { text: "雾", icon: "🌫️" };
    if (code <= 67) return { text: "雨", icon: "🌧️" };
    if (code <= 77) return { text: "雪", icon: "❄️" };
    if (code <= 82) return { text: "阵雨", icon: "🌧️" };
    if (code <= 99) return { text: "雷暴", icon: "⛈️" };
    return { text: "未知", icon: "🌡️" };
  }
  const CITY_COORDS = {
    "北京":[39.9,116.4],"上海":[31.2,121.5],"广州":[23.1,113.3],"深圳":[22.55,114.1],
    "杭州":[30.3,120.2],"南京":[32.1,118.8],"武汉":[30.6,114.3],"成都":[30.7,104.1],
    "重庆":[29.6,106.5],"西安":[34.3,108.9],"天津":[39.1,117.2],"苏州":[31.3,120.6],
    "东莞":[23.0,113.7],"长沙":[28.2,112.9],"郑州":[34.7,113.6],"济南":[36.7,117.0],
    "青岛":[36.1,120.4],"沈阳":[41.8,123.4],"大连":[38.9,121.6],"昆明":[25.0,102.7],
    "厦门":[24.5,118.1],"福州":[26.1,119.3],"合肥":[31.8,117.2],"南昌":[28.7,115.9],
    "贵阳":[26.6,106.7],"南宁":[22.8,108.3],"海口":[20.0,110.3],"石家庄":[38.0,114.5],
    "太原":[37.9,112.5],"哈尔滨":[45.8,126.6],"长春":[43.9,125.3],"兰州":[36.1,103.8],
    "乌鲁木齐":[43.8,87.6],"呼和浩特":[40.8,111.7],"银川":[38.5,106.2],"西宁":[36.6,101.8],
    "拉萨":[29.6,91.1],"香港":[22.3,114.2],"澳门":[22.2,113.5],"台北":[25.0,121.5]
  };
  async function getWeather(city) {
    let lat, lon, name = city;
    const coords = CITY_COORDS[city];
    if (coords) { lat = coords[0]; lon = coords[1]; }
    else {
      const geoRes = await fetch(`https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(city)}&count=1&language=zh`);
      const geo = await geoRes.json();
      if (!geo.results || !geo.results.length) return null;
      lat = geo.results[0].latitude;
      lon = geo.results[0].longitude;
      name = geo.results[0].name || city;
    }
    const wRes = await fetch(`https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current=temperature_2m,weather_code&timezone=auto`);
    const w = await wRes.json();
    return { name, temp: Math.round(w.current.temperature_2m), code: w.current.weather_code };
  }
  function applyWeather(el, data) {
    const iconEl = el.querySelector(".cc-weather-icon");
    const tempEl = el.querySelector(".cc-weather-temp");
    const statusEl = el.querySelector(".cc-weather-status");
    if (!data) {
      if (statusEl) statusEl.textContent = "获取失败";
      return;
    }
    const { name, temp, code } = data;
    const w = weatherCode(code);
    if (iconEl) iconEl.textContent = w.icon;
    if (tempEl) tempEl.textContent = temp + "°";
    if (statusEl) statusEl.textContent = w.text;
  }
  async function fetchWeather() {
    const els = document.querySelectorAll(".cc-weather:not(.cc-weather-loaded)");
    for (const el of els) {
      const city = el.dataset.city || "深圳";
      el.classList.add("cc-weather-loaded");
      if (weatherCache[city]) { applyWeather(el, weatherCache[city]); continue; }
      try {
        const data = await getWeather(city);
        weatherCache[city] = data;
        applyWeather(el, data);
      } catch {
        applyWeather(el, null);
      }
    }
  }

  function dateWidget(p) {
    const format = p.format || "full";
    const color = safeColor(p.color, "#ffffff");
    return `<div style="color:${color};text-align:center">
      <div class="cc-dtline" data-format="${format}" style="font-size:${num(p.fontSize,30)}px"></div>
      <div style="color:#94a3b8;font-size:18px;margin-top:4px">${p.label||""}</div>
    </div>`;
  }

  function countdownWidget(p) {
    const title = p.title || "";
    const color = safeColor(p.color, "#ffffff");
    const titleColor = safeColor(p.titleColor, "#fbbf24");
    return `<div style="color:${color};text-align:center">
      ${title ? `<div style="color:${titleColor};font-size:18px;margin-bottom:6px">${title}</div>` : ''}
      <div class="cc-cdline" data-target="${p.targetTime||""}" style="font-family:Consolas,monospace;font-size:${num(p.fontSize,72)}px;font-weight:700">--:--:--</div>
    </div>`;
  }

  // 温湿度数据：由页面轮询平台接口后通过 setTempHumidity 注入，温度/湿度两个组件共用
  let thData = { temp: null, humidity: null, online: false };

  function setTempHumidity(data) {
    thData = data || { temp: null, humidity: null, online: false };
    update();
  }

  function temperatureWidget(p) {
    const color = safeColor(p.color, "#ffffff");
    const prefix = p.prefix === undefined ? "温度：" : p.prefix;
    const fs = num(p.fontSize, 44);
    const ufs = num(p.unitFontSize, Math.round(fs * 0.6));
    const pfs = num(p.prefixFontSize, ufs);
    return `<div class="cc-th" style="width:5.6em;text-align:center">
      <div style="font-family:Arial,sans-serif;font-size:${fs}px;color:${color};font-weight:700;line-height:1.2;white-space:nowrap">
        ${prefix ? `<span style="font-size:${pfs}px;font-weight:400">${prefix}</span>` : ''}<span class="cc-th-temp">00.0</span><span style="font-size:${ufs}px">℃</span>
      </div>
    </div>`;
  }

  function humidityWidget(p) {
    const color = safeColor(p.color, "#ffffff");
    const prefix = p.prefix === undefined ? "湿度：" : p.prefix;
    const fs = num(p.fontSize, 44);
    const ufs = num(p.unitFontSize, Math.round(fs * 0.6));
    const pfs = num(p.prefixFontSize, ufs);
    return `<div class="cc-th" style="width:5.6em;text-align:center">
      <div style="font-family:Arial,sans-serif;font-size:${fs}px;color:${color};font-weight:700;line-height:1.2;white-space:nowrap">
        ${prefix ? `<span style="font-size:${pfs}px;font-weight:400">${prefix}</span>` : ''}<span class="cc-th-humi">00.0</span><span style="font-size:${ufs}px">%</span>
      </div>
    </div>`;
  }

  function noticeWidget(p) {
    const titleColor = safeColor(p.titleColor, "#fbbf24");
    const contentColor = safeColor(p.contentColor, "#ffffff");
    const title = p.title || "";
    return `<div style="color:${contentColor};max-width:1200px">
      ${title ? `<div style="color:${titleColor};font-size:20px;font-weight:600;margin-bottom:6px">${title}</div>` : ''}
      <div style="font-size:30px;line-height:1.5">${p.content || "暂无通知"}</div>
    </div>`;
  }

  function textWidget(p) {
    return `<div style="color:#fff;font-size:${p.fontSize||28}px;text-align:center">${p.content||p.text||""}</div>`;
  }

  function titleWidget(p) {
    const color = safeColor(p.color, "#fbbf24");
    return `<div style="color:${color};font-size:${num(p.fontSize,34)}px;font-weight:600;text-align:center;letter-spacing:2px">${p.content||p.text||""}</div>`;
  }

  function bodyWidget(p) {
    const color = safeColor(p.color, "#ffffff");
    return `<div style="color:${color};font-size:${num(p.fontSize,30)}px;line-height:1.5;text-align:center;max-width:1400px">${p.content||p.text||""}</div>`;
  }

  function renderNotice(title, content, fontSize) {
    const safe = (s) => (s == null ? "" : String(s).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c])));
    // 字号可调：内容默认 48px；标题胶囊按比例缩放（最小 24px），保证两者视觉协调
    const fsz = (typeof fontSize === 'number' && fontSize > 0) ? Math.round(fontSize) : 48;
    const tsz = Math.max(24, Math.round(fsz * 0.62));
    const padY = Math.max(8, Math.round(fsz * 0.16));
    const padX = Math.max(28, Math.round(fsz * 0.55));
    return `<div style="color:#fff;text-align:center;position:relative;height:100%">
      <div style="position:absolute;top:20px;left:50%;transform:translateX(-50%);display:inline-flex;align-items:center;gap:8px;background:linear-gradient(135deg,#2563eb,#3b82f6);padding:${padY}px ${padX}px;border-radius:999px;font-size:${tsz}px;font-weight:600;letter-spacing:2px">📢 ${safe(title || "实时广播")}</div>
      <div style="position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);font-size:${fsz}px;font-weight:700;line-height:1.5;max-width:1800px;word-break:break-all">${safe(content || "")}</div>
    </div>`;
  }

  function renderCountdown(title, targetTime, titleFontSize) {
    const safe = (s) => (s == null ? "" : String(s).replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c])));
    // 标题字号可调，默认 20px；与 110px 的时间形成 1:3~1:5 的比例
    const tfs = (typeof titleFontSize === 'number' && titleFontSize > 0) ? Math.round(titleFontSize) : 20;
    const padY = Math.max(8, Math.round(tfs * 0.4));
    const padX = Math.max(28, Math.round(tfs * 1.4));
    return `<div style="color:#fff;text-align:center;position:relative;height:100%">
      <div style="position:absolute;top:20px;left:50%;transform:translateX(-50%);display:inline-flex;align-items:center;gap:8px;background:linear-gradient(135deg,#f59e0b,#f97316);padding:${padY}px ${padX}px;border-radius:999px;font-size:${tfs}px;font-weight:600;letter-spacing:2px">⏳ ${safe(title || "倒计时")}</div>
      <div class="cc-cdline" data-target="${escAttr(targetTime)}" style="position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);font-family:Consolas,monospace;font-size:110px;font-weight:700">--:--:--</div>
    </div>`;
  }

  function update() {
    const now = new Date();
    const h = now.getHours(), m = now.getMinutes(), s = now.getSeconds();
    const pad = n => String(n).padStart(2, "0");
    const week = "日一二三四五六"[now.getDay()];
    const ymd = `${now.getFullYear()}-${pad(now.getMonth()+1)}-${pad(now.getDate())}`;

    document.querySelectorAll(".cc-pointer").forEach(svg => {
      const hh = svg.querySelector(".h-hand");
      if (hh) hh.setAttribute("transform", `rotate(${((h%12)*30 + m*0.5)} 100 100)`);
      const mh = svg.querySelector(".m-hand");
      if (mh) mh.setAttribute("transform", `rotate(${m*6 + s*0.1} 100 100)`);
      const sh = svg.querySelector(".s-hand");
      if (sh) sh.setAttribute("transform", `rotate(${s*6} 100 100)`);
    });
    document.querySelectorAll(".cc-time").forEach(el => el.textContent = `${pad(h)}:${pad(m)}:${pad(s)}`);
    document.querySelectorAll(".cc-date").forEach(el => el.textContent = `${ymd} 星期${week}`);
    document.querySelectorAll(".cc-dtline").forEach(el => {
      const fmt = el.dataset.format || "full";
      const y = now.getFullYear(), mo = now.getMonth()+1, d = now.getDate();
      let txt;
      if (fmt === "week") txt = `星期${week}`;
      else if (fmt === "md_week") txt = `${mo}月${d}日 星期${week}`;
      else if (fmt === "md") txt = `${mo}月${d}日`;
      else if (fmt === "ymd") txt = `${y}年${mo}月${d}日`;
      else txt = `${y}年${mo}月${d}日 星期${week}`;
      el.textContent = txt;
    });
    document.querySelectorAll(".cc-cdline").forEach(el => {
      const target = el.dataset.target;
      if (!target) { el.textContent = "未设置"; return; }
      const diff = new Date(target).getTime() - now.getTime();
      if (diff <= 0) { el.textContent = "已结束"; return; }
      const dd = Math.floor(diff/86400000), hh2 = Math.floor(diff%86400000/3600000), mm2 = Math.floor(diff%3600000/60000), ss2 = Math.floor(diff%60000/1000);
      el.textContent = (dd>0?dd+"天 ":"") + [hh2,mm2,ss2].map(pad).join(":");
    });
    document.querySelectorAll(".cc-th").forEach(el => {
      const t = el.querySelector(".cc-th-temp");
      const h = el.querySelector(".cc-th-humi");
      const ok = thData && thData.online !== false;
      if (t) t.textContent = (ok && thData.temp != null) ? fmt1(thData.temp) : "00.0";
      if (h) h.textContent = (ok && thData.humidity != null) ? fmt1(thData.humidity) : "00.0";
    });
    document.querySelectorAll(".cc-flip").forEach(flip => {
      const digitEls = flip.querySelectorAll(".cc-flip-digit");
      if (!digitEls.length) return;
      const showSec = digitEls.length === 6;
      const str = showSec ? `${pad(h)}${pad(m)}${pad(s)}` : `${pad(h)}${pad(m)}`;
      digitEls.forEach((d, i) => {
        const top = d.querySelector(".cc-flip-top-v");
        const bottom = d.querySelector(".cc-flip-bottom-v");
        const fold = d.querySelector(".cc-flip-fold");
        const foldV = d.querySelector(".cc-flip-fold-v");
        if (!top || !bottom || !fold || !foldV) return;
        const c = str[i] || "0";
        if (top.textContent !== c) {
          const old = top.textContent;
          foldV.textContent = old;
          fold.style.opacity = "1";
          fold.style.transform = "rotateX(0deg)";
          const anim = fold.animate(
            [{ transform: "rotateX(0deg)" }, { transform: "rotateX(-180deg)" }],
            { duration: 400, easing: "cubic-bezier(.4,0,.2,1)" }
          );
          setTimeout(() => {
            top.textContent = c;
            bottom.textContent = c;
          }, 200);
          anim.onfinish = () => {
            fold.style.opacity = "0";
            fold.style.transform = "rotateX(0deg)";
          };
        }
      });
    });
  }

  if (!window.__ccTimer) {
    window.__ccTimer = setInterval(update, 1000);
  }
  update();

  return { renderLayout, renderWidget, update, isPercentPos, fetchWeather, renderNotice, renderCountdown, setTempHumidity, scaleOf };
})();

export default CCRender;
