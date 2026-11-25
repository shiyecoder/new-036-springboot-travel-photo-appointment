<template>
  <div>
    <div class="page-head">
      <h1>返工管理</h1>
      <p>客户对成片不满意可申请返工；前 2 次免费，第 3 次起每次 50 元</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid g3 kb">
      <div class="card kpi bad">
        <div class="lb"><el-icon><RefreshLeft /></el-icon>返工中</div>
        <div class="vl">{{ stat.doing }}<em>单</em></div>
        <div class="sub">等待修图师重新提交</div>
      </div>
      <div class="card kpi warm">
        <div class="lb"><el-icon><Money /></el-icon>返工扣款</div>
        <div class="vl">{{ money(stat.fee) }}</div>
        <div class="sub">超过 2 次的部分按 50 元/次</div>
      </div>
      <div class="card kpi">
        <div class="lb"><el-icon><Warning /></el-icon>累计返工次数</div>
        <div class="vl">{{ stat.times }}<em>次</em></div>
        <div class="sub">全部修片任务合计</div>
      </div>
    </div>

    <div class="grid g23 mt14">
      <div class="card">
        <div class="card-h"><b>返工中的订单</b><span>共 {{ total }} 单</span></div>
        <el-table :data="rows" v-loading="loading" style="width: 100%">
          <el-table-column label="订单 / 套餐" min-width="200">
            <template #default="{ row }">
              <div class="cell-t">
                <img :src="row.cover" :alt="row.packageName" />
                <div>
                  <b class="num">{{ row.orderNo }}</b>
                  <i>{{ row.packageName }}</i>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="customerName" label="客户" width="90" />
          <el-table-column prop="retoucherName" label="修图师" width="90">
            <template #default="{ row }">{{ row.retoucherName || '—' }}</template>
          </el-table-column>
          <el-table-column label="返工次数" width="92" align="center">
            <template #default="{ row }">
              <span class="num" :class="{ bad: row.reworkCount > 2 }">{{ row.reworkCount }}</span> 次
            </template>
          </el-table-column>
          <el-table-column label="扣款" width="92" align="right">
            <template #default="{ row }">
              <span class="num" :class="row.reworkFee > 0 ? 'amount' : 'dim'">{{ money(row.reworkFee || 0) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="reworkReason" label="返工原因" min-width="160" show-overflow-tooltip />
          <el-table-column label="状态" width="92">
            <template #default="{ row }">
              <span class="pill" :class="taskType(row.status)">{{ taskText(row.status) }}</span>
            </template>
          </el-table-column>
        </el-table>

        <el-pagination
          v-model:current-page="q.page"
          v-model:page-size="q.size"
          :total="total"
          :page-sizes="[6, 12, 20]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="reload"
        />
      </div>

      <div class="card">
        <div class="card-h"><b>返工原因分布</b><span>按次数累计</span></div>
        <ChartBox :option="optReason" :height="230" />
        <div class="divider"></div>
        <div class="rule">
          <div class="rt">计费规则</div>
          <div class="kv"><span class="k">第 1–2 次</span><span class="v">修图师免费返工</span></div>
          <div class="kv"><span class="k">第 3 次起</span><span class="v">每次 50 元，从结算中扣除</span></div>
          <div class="kv"><span class="k">扣款对象</span><span class="v">承接该任务的修图师</span></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh, RefreshLeft, Money, Warning } from '@element-plus/icons-vue'
import ChartBox from '../components/ChartBox.vue'
import { pageRetouch, statDashboard } from '../api'
import { money, taskText, taskType } from '../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const charts = ref({})
const stat = reactive({ doing: 0, fee: 0, times: 0 })

const q = reactive({ page: 1, size: 6 })

const axis = { axisLine: { lineStyle: { color: '#e6e1d8' } }, axisLabel: { color: '#8e93a3', fontSize: 10.5 } }

const optReason = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 8, right: 12, top: 12, bottom: 4, containLabel: true },
  xAxis: { type: 'value', minInterval: 1, ...axis, splitLine: { lineStyle: { color: '#f1eee7' } } },
  yAxis: {
    type: 'category',
    data: charts.value.reworkReason ? charts.value.reworkReason.labels.slice().reverse() : [],
    ...axis
  },
  series: [
    {
      type: 'bar',
      data: charts.value.reworkReason ? charts.value.reworkReason.values.slice().reverse() : [],
      barWidth: 13,
      itemStyle: { color: '#C0453C', borderRadius: [0, 3, 3, 0] }
    }
  ]
}))

async function load() {
  loading.value = true
  try {
    const res = await pageRetouch({ page: q.page, size: q.size, status: 4 })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  q.page = 1
  load()
}

async function loadStat() {
  const res = await pageRetouch({ page: 1, size: 100 })
  const list = res.data.records || []
  stat.doing = list.filter((x) => x.status === 4).length
  stat.fee = list.reduce((s, x) => s + Number(x.reworkFee || 0), 0)
  stat.times = list.reduce((s, x) => s + (x.reworkCount || 0), 0)
  const d = await statDashboard()
  charts.value = d.data.charts || {}
}

onMounted(() => {
  load()
  loadStat()
})
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}

.bad {
  color: var(--bad);
  font-weight: 600;
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.dim {
  color: var(--t3);
}

.rule .rt {
  font-size: 12.5px;
  font-weight: 600;
  margin-bottom: 6px;
}
</style>
