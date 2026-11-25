<template>
  <div ref="el" :style="{ height: height + 'px', width: '100%' }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

/**
 * ECharts 轻封装：统一配色与网格，容器高度固定，避免工作台出现滚动条。
 */
const props = defineProps({
  option: { type: Object, required: true },
  height: { type: Number, default: 150 }
})

const el = ref(null)
let chart = null

const PALETTE = ['#3A4A78', '#E08A3C', '#2E8CA8', '#2E9E6B', '#C77B18', '#8E93A3']

function base(opt) {
  return {
    color: PALETTE,
    grid: { left: 8, right: 10, top: 14, bottom: 4, containLabel: true },
    textStyle: { fontFamily: 'Inter, "PingFang SC", "Microsoft YaHei", sans-serif' },
    ...opt
  }
}

function render() {
  if (!chart) return
  chart.setOption(base(props.option), true)
}

function resize() {
  if (chart) chart.resize()
}

onMounted(() => {
  chart = echarts.init(el.value)
  render()
  window.addEventListener('resize', resize)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  if (chart) chart.dispose()
})
</script>
