<template>
  <div>
    <div class="page-head">
      <h1>统计分析</h1>
      <p>全部数字从订单、修片任务与套餐实表现算，不做缓存</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi">
        <div class="lb"><el-icon><Tickets /></el-icon>累计订单</div>
        <div class="vl">{{ kpi.totalOrders || 0 }}<em>单</em></div>
        <div class="sub">含已取消</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><CircleCheck /></el-icon>已交付</div>
        <div class="vl">{{ kpi.finished || 0 }}<em>单</em></div>
        <div class="sub">交付率 {{ kpi.conversion || 0 }}%</div>
      </div>
      <div class="card kpi warm">
        <div class="lb"><el-icon><Money /></el-icon>客单价</div>
        <div class="vl">{{ money(kpi.avgAmount) }}</div>
        <div class="sub">订单金额均值</div>
      </div>
      <div class="card kpi bad">
        <div class="lb"><el-icon><RefreshLeft /></el-icon>累计返工</div>
        <div class="vl">{{ kpi.reworkTotal || 0 }}<em>次</em></div>
        <div class="sub">涉及 {{ kpi.extraOrders || 0 }} 个修片任务</div>
      </div>
    </div>

    <div class="grid g2 mt14">
      <div class="card">
        <div class="card-h"><b>近 6 个月营收</b><span>已剔除以取消订单</span></div>
        <ChartBox :option="optRevenue" :height="230" />
      </div>
      <div class="card">
        <div class="card-h"><b>摄影师接单排行</b><span>Top 6</span></div>
        <ChartBox :option="optRank" :height="230" />
      </div>
    </div>

    <div class="grid g2 mt14">
      <div class="card">
        <div class="card-h"><b>套餐价格带分布</b><span>在售套餐</span></div>
        <ChartBox :option="optBand" :height="220" />
      </div>
      <div class="card">
        <div class="card-h"><b>修片准时率</b><span>7 天内提交占比</span></div>
        <ChartBox :option="optOnTime" :height="220" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh, Tickets, CircleCheck, Money, RefreshLeft } from '@element-plus/icons-vue'
import ChartBox from '../components/ChartBox.vue'
import { statOverview } from '../api'
import { money } from '../utils/format'

const kpi = reactive({})
const charts = ref({})

const axis = { axisLine: { lineStyle: { color: '#e6e1d8' } }, axisLabel: { color: '#8e93a3', fontSize: 10.5 } }
const split = { splitLine: { lineStyle: { color: '#f1eee7' } } }

const L = (k) => (charts.value[k] ? charts.value[k].labels : [])
const V = (k) => (charts.value[k] ? charts.value[k].values : [])

const optRevenue = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (v) => '¥' + v },
  grid: { left: 10, right: 14, top: 16, bottom: 4, containLabel: true },
  xAxis: { type: 'category', data: L('monthRevenue'), ...axis },
  yAxis: { type: 'value', ...axis, ...split },
  series: [
    {
      type: 'bar',
      data: V('monthRevenue'),
      barWidth: 22,
      itemStyle: { color: '#3A4A78', borderRadius: [4, 4, 0, 0] }
    }
  ]
}))

const optRank = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 10, right: 16, top: 12, bottom: 4, containLabel: true },
  xAxis: { type: 'value', minInterval: 1, ...axis, ...split },
  yAxis: { type: 'category', data: L('photoRank').slice().reverse(), ...axis },
  series: [
    {
      type: 'bar',
      data: V('photoRank').slice().reverse(),
      barWidth: 14,
      itemStyle: { color: '#E08A3C', borderRadius: [0, 4, 4, 0] }
    }
  ]
}))

const optBand = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 个套餐（{d}%）' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#5b6070' } },
  series: [
    {
      type: 'pie',
      radius: ['46%', '70%'],
      center: ['50%', '44%'],
      label: { show: true, formatter: '{b}', fontSize: 10.5, color: '#5b6070' },
      labelLine: { length: 8, length2: 6 },
      data: L('priceBand').map((n, i) => ({ name: n, value: V('priceBand')[i] }))
    }
  ]
}))

const optOnTime = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (v) => v + '%' },
  grid: { left: 10, right: 14, top: 16, bottom: 4, containLabel: true },
  xAxis: { type: 'category', boundaryGap: false, data: L('onTime'), ...axis },
  yAxis: { type: 'value', max: 100, ...axis, ...split },
  series: [
    {
      type: 'line',
      data: V('onTime'),
      smooth: true,
      symbolSize: 6,
      lineStyle: { width: 2, color: '#2E8CA8' },
      itemStyle: { color: '#2E8CA8' },
      areaStyle: { color: 'rgba(46,140,168,.12)' }
    }
  ]
}))

async function load() {
  const res = await statOverview()
  Object.assign(kpi, res.data.kpi || {})
  charts.value = res.data.charts || {}
}

onMounted(load)
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}
</style>
