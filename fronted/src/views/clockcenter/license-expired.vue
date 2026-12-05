<template>
  <div class="lic-wrap">
    <div class="lic-card">
      <h1 class="lic-title">软件使用期限</h1>
      <div class="lic-field">
        <label>密钥：</label>
        <input
          v-model="key"
          type="text"
          class="lic-input"
          placeholder="请输入期限密钥"
          autofocus
          @keyup.enter="submit" />
      </div>
      <button class="lic-btn" :disabled="loading" @click="submit">
        <svg v-if="!loading" width="18" height="18" viewBox="0 0 18 18" fill="none">
          <path d="M3.5 9.5L7 13L14 5.5" stroke="#fff" stroke-width="2.2"
                stroke-linecap="round" stroke-linejoin="round" />
        </svg>
        <span v-else class="lic-loading">提交中…</span>
      </button>
      <p v-if="err" class="lic-err">{{ err }}</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import request from '@/utils/request'

const key = ref('')
const err = ref('')
const loading = ref(false)

async function submit() {
  err.value = ''
  const v = key.value.trim()
  if (!v) {
    err.value = '密钥不能为空'
    return
  }
  loading.value = true
  try {
    const r = await request({
      url: '/license/renew',
      method: 'post',
      data: { key: v }
    })
    if (r.code === 200) {
      location.href = '/index'
    } else {
      err.value = r.msg || '密钥无效'
    }
  } catch (e) {
    err.value = (e && e.message) || '提交失败，请检查服务器'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.lic-wrap {
  position: fixed;
  inset: 0;
  background: #3b4048;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}
.lic-card {
  width: 420px;
  background: #fff;
  border-radius: 5px;
  padding: 30px 34px 34px;
  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.18);
}
.lic-title {
  margin: 0 0 26px;
  font-size: 19px;
  font-weight: 600;
  color: #2c2c2a;
  text-align: center;
  letter-spacing: 1px;
}
.lic-field {
  margin-bottom: 18px;
}
.lic-field label {
  display: block;
  font-size: 14px;
  color: #444;
  margin-bottom: 7px;
}
.lic-input {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 12px;
  border: 1px solid #cfd4da;
  border-radius: 4px;
  font-size: 14px;
  font-family: Consolas, Menlo, monospace;
  outline: none;
  transition: border-color 0.15s;
}
.lic-input:focus {
  border-color: #4a90d9;
}
.lic-btn {
  width: 100%;
  height: 42px;
  border: none;
  border-radius: 4px;
  background: #4a90d9;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}
.lic-btn:hover:not(:disabled) {
  background: #3d7fc4;
}
.lic-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}
.lic-loading {
  color: #fff;
  font-size: 14px;
}
.lic-err {
  margin: 12px 0 0;
  font-size: 13px;
  color: #c53030;
  text-align: center;
}
</style>
