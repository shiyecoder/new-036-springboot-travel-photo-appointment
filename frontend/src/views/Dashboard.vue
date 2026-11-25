<template>
  <div v-if="store.isManager" class="dash">
    <div class="page-head">
      <h1>工作台</h1>
      <p>
        {{ todayText }} · 你好 {{ store.displayName }}，今天有
        <b>{{ kpi.pendingRetouch || 0 }}</b> 单待修片、<b>{{ kpi.pendingRework || 0 }}</b> 单待返工
      </p>
      <div class="grow"></div>
      <router-link to="/orders">
        <el-button size="small" plain>查看全部订单</el-button>
      </router-link>
      <router-link to="/slots">
        <el-button size="small" type="primary">排新档期</el-button>
      </router-link>
    </div>

    <!-- KPI 一排 4 个 -->
    <div class="grid g4 kb">
      <div class="card kpi">
        <div class="lb"><el-icon><Document /></el-icon>本月新增订单</div>
        <div class="vl">{{ kpi.monthOrders || 0 }}<em>单</em></div>
        <div class="sub">较上月按创建时间统计</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><MagicStick /></el-icon>待修片任务</div>
        <div class="vl">{{ kpi.pendingRetouch || 0 }}<em>单</em></div>
        <div class="sub">含待领取与修图中</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><Files /></el-icon>本月已交付</div>
        <div class="vl">{{ kpi.monthDeliver || 0 }}<em>单</em></div>
        <div class="sub">客户已确认成片</div>
      </div>
      <div class="card kpi bad">
        <div class="lb"><el-icon><RefreshLeft /></el-icon>待处理返工</div>
        <div class="vl">{{ kpi.pendingRework || 0 }}<em>单</em></div>
        <div class="sub">返工超 2 次按 50 元/次计费</div>
      </div>
    </div>

    <!-- 6 个图表，两排各 3 个，整页一屏 -->
    <div class="grid g3 mt14 cb">
      <div class="card">
        <div class="card-h"><b>近 7 天预约量</b><span>按创建时间</span></div>
        <ChartBox :option="optWeek" :height="150" />
      </div>
      <div class="card">
        <div class="card-h"><b>套餐销量占比</b><span>剔除已取消</span></div>
        <ChartBox :option="optShare" :height="150" />
      </div>
      <div class="card">
        <div class="card-h"><b>客源城市分布</b><span>Top 6</span></div>
        <ChartBox :option="optCity" :height="150" />
      </div>
    </div>

    <div class="grid g3 mt14 cb">
      <div class="card">
        <div class="card-h"><b>订单状态分布</b><span>全量</span></div>
        <ChartBox :option="optStatus" :height="150" />
      </div>
      <div class="card">
        <div class="card-h"><b>平均交付周期</b><span>近 6 个月 / 天</span></div>
        <ChartBox :option="optCycle" :height="150" />
      </div>
      <div class="card">
        <div class="card-h"><b>返工原因</b><span>按次数累计</span></div>
        <ChartBox :option="optRework" :height="150" />
      </div>
    </div>
  </div>

  <div v-else class="empty">正在跳转到你的工作台…</div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ChartBox from '../components/ChartBox.vue'
import { statDashboard } from '../api'
import { store } from '../store/user'
import { today } from '../utils/format'

const router = useRouter()
const kpi = reactive({})
const charts = ref({})
const todayText = computed(() => today().replace(/-/g, ' / '))

const axis = { axisLine: { lineStyle: { color: '#e6e1d8' } }, axisLabel: { color: '#8e93a3', fontSize: 10.5 } }
const split = { splitLine: { lineStyle: { color: '#f1eee7' } } }

const labels = (k) => (charts.value[k] ? charts.value[k].labels : [])
const values = (k) => (charts.value[k] ? charts.value[k].values : [])

const optWeek = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: labels('weekBookings'), ...axis },
  yAxis: { type: 'value', minInterval: 1, ...axis, ...split },
  series: [
    {
      type: 'bar',
      data: values('weekBookings'),
      barWidth: 14,
      itemStyle: { color: '#3A4A78', borderRadius: [3, 3, 0, 0] }
    }
  ]
}))

const optShare = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 单（{d}%）' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10.5, color: '#5b6070' } },
  series: [
    {
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: { show: false },
      data: labels('packageShare').map((n, i) => ({ name: n, value: values('packageShare')[i] }))
    }
  ]
}))

const optCity = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 8, right: 10, top: 10, bottom: 4, containLabel: true },
  xAxis: { type: 'value', minInterval: 1, ...axis, ...split },
  yAxis: { type: 'category', data: labels('cityDist').slice().reverse(), ...axis },
  series: [
    {
      type: 'bar',
      data: values('cityDist').slice().reverse(),
      barWidth: 12,
      itemStyle: { color: '#E08A3C', borderRadius: [0, 3, 3, 0] }
    }
  ]
}))

const optStatus = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: labels('statusDist'), ...axis },
  yAxis: { type: 'value', minInterval: 1, ...axis, ...split },
  series: [
    {
      type: 'bar',
      data: values('statusDist'),
      barWidth: 16,
      itemStyle: { color: '#2E8CA8', borderRadius: [3, 3, 0, 0] }
    }
  ]
}))

const optCycle = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (v) => v + ' 天' },
  xAxis: { type: 'category', boundaryGap: false, data: labels('cycleTrend'), ...axis },
  yAxis: { type: 'value', ...axis, ...split },
  series: [
    {
      type: 'line',
      data: values('cycleTrend'),
      smooth: true,
      symbolSize: 5,
      lineStyle: { width: 2, color: '#2E9E6B' },
      itemStyle: { color: '#2E9E6B' },
      areaStyle: { color: 'rgba(46,158,107,.12)' }
    }
  ]
}))

const optRework = computed(() => ({
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: labels('reworkReason'), ...axis },
  yAxis: { type: 'value', minInterval: 1, ...axis, ...split },
  series: [
    {
      type: 'bar',
      data: values('reworkReason'),
      barWidth: 16,
      itemStyle: { color: '#C0453C', borderRadius: [3, 3, 0, 0] }
    }
  ]
}))

onMounted(async () => {
  if (!store.isManager) {
    router.replace(store.isPhotographer ? '/my-slots' : '/my-tasks')
    return
  }
  const res = await statDashboard()
  Object.assign(kpi, res.data.kpi || {})
  charts.value = res.data.charts || {}
})
</script>

<style scoped>
.dash {
  height: 100%;
}

.kb .kpi {
  padding: 13px 16px;
}

.cb .card {
  padding: 13px 15px 6px;
}

.cb .card-h {
  margin-bottom: 4px;
}

.page-head b {
  color: var(--warm);
  font-weight: 600;
}
</style>
