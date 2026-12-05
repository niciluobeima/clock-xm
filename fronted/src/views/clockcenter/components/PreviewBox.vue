<template>
  <div ref="box" class="preview-box" :style="{ height: boxHeight + 'px' }">
    <div class="preview-inner" :style="{ transform: 'scale(' + scale + ')' }" v-html="html"></div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import CCRender from '@/utils/ccrender'

const props = defineProps({
  layoutJson: { type: String, default: '{}' }
})

const box = ref(null)
const html = ref('')
const scale = ref(0.4)
const boxHeight = ref(180)
let ro = null

function render() {
  html.value = CCRender.renderLayout(props.layoutJson || '{}')
  setTimeout(() => { CCRender.update(); CCRender.fetchWeather(); measure() }, 0)
}

function measure() {
  const el = box.value
  if (!el) return
  const w = el.clientWidth
  scale.value = w / 1920
  boxHeight.value = Math.round(510 * scale.value)
}

onMounted(() => {
  render()
  if (typeof ResizeObserver !== 'undefined') {
    ro = new ResizeObserver(() => measure())
    ro.observe(box.value)
  }
})
onBeforeUnmount(() => { if (ro) ro.disconnect() })
watch(() => props.layoutJson, render)
</script>

<style scoped>
.preview-box { position: relative; width: 100%; overflow: hidden; background: #000; }
.preview-inner { position: absolute; left: 0; top: 0; transform-origin: top left; }
</style>
