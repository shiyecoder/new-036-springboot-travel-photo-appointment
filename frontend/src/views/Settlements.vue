<template>
  <div>
    <div class="page-head">
      <h1>结算管理</h1>
      <p>摄影师按订单金额 45% 分成，修图师按 25 元/张计件，返工超 2 次部分从结算中扣除</p>
      <div class="grow"></div>
      <el-date-picker v-model="month" type="month" value-format="YYYY-MM" placeholder="结算月份" style="width: 150px" @change="refreshAll" />
      <el-button type="primary" :icon="Money" :loading="generating" @click="generate">生成本月账单</el-button>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi">
        <div class="lb"><el-icon><TrendCharts /></el-icon>本月营收</div>
        <div class="vl">{{ money(s.revenue) }}</div>
        <div class="sub">已交付订单 {{ s.orderCount || 0 }} 单</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><Camera /></el-icon>摄影师分成</div>
        <div class="vl">{{ money(s.photoShare) }}</div>
        <div class="sub">订单金额 45%</div>
      </div>
      <div class="card kpi warm">
        <div class="lb"><el-icon><MagicStick /></el-icon>修图计件</div>
        <div class="vl">{{ money(s.retouchPay) }}</div>
        <div class="sub">25 元/张，含返工扣款后</div>
      </div>
      <div class="card kpi bad">
        <div class="lb"><el-icon><RefreshLeft /></el-icon>返工扣款</div>
        <div class="vl">{{ money(s.reworkDeduct) }}</div>
        <div class="sub">超 2 次部分 50 元/次</div>
      </div>
    </div>

    <div class="card mt14">
      <div class="filters">
        <el-select v-model="q.status" placeholder="全部结算状态" clearable @change="reload">
          <el-option label="待发放" :value="0" />
          <el-option label="已发放" :value="1" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="q.status = null; reload()">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="结算月份" width="110">
          <template #default="{ row }"><span class="num">{{ row.settleMonth }}</span></template>
        </el-table-column>
        <el-table-column label="结算对象" min-width="150">
          <template #default="{ row }">
            <div class="cell-t">
              <span class="tag" :class="row.targetType">{{ targetTypeText(row.targetType) }}</span>
              <b>{{ row.targetName }}</b>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="完成单数" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.orderCount }}</span></template>
        </el-table-column>
        <el-table-column label="成片张数" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.photoCount }}</span></template>
        </el-table-column>
        <el-table-column label="返工扣款" width="106" align="right">
          <template #default="{ row }">
            <span class="num" :class="Number(row.reworkDeduct) > 0 ? 'bad' : 'dim'">{{ money(row.reworkDeduct || 0) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="应结金额" width="120" align="right">
          <template #default="{ row }"><span class="num amount">{{ money(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'ok' : 'warn'">{{ row.status === 1 ? '已发放' : '待发放' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 1" link type="primary" size="small" @click="settle(row)">确认发放</el-button>
            <span v-else class="dim">已完成</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page"
        v-model:page-size="q.size"
        :total="total"
        :page-sizes="[8, 12, 20]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="load"
        @size-change="reload"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Money, TrendCharts, Camera, MagicStick, RefreshLeft } from '@element-plus/icons-vue'
import { pageSettlement, settlementSummary, generateSettlement, settleOne } from '../api'
import { money, currentMonth, targetTypeText } from '../utils/format'

const loading = ref(false)
const generating = ref(false)
const rows = ref([])
const total = ref(0)
const month = ref(currentMonth())
const s = reactive({ revenue: 0, photoShare: 0, retouchPay: 0, reworkDeduct: 0, orderCount: 0 })

const q = reactive({ page: 1, size: 8, status: null })

async function load() {
  loading.value = true
  try {
    const res = await pageSettlement({
      page: q.page,
      size: q.size,
      month: month.value || undefined,
      status: q.status === null || q.status === '' ? undefined : q.status
    })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  const res = await settlementSummary(month.value || undefined)
  Object.assign(s, res.data || {})
}

function reload() {
  q.page = 1
  load()
}

function refreshAll() {
  reload()
  loadSummary()
}

async function generate() {
  try {
    await ElMessageBox.confirm(
      `将按 ${month.value} 的已交付订单重新生成摄影师分成与修图师计件账单（可重复执行，金额会被覆盖），确定吗？`,
      '生成账单',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  generating.value = true
  try {
    const res = await generateSettlement(month.value)
    ElMessage.success(`已生成 ${res.data.rows || 0} 条结算记录`)
    refreshAll()
  } finally {
    generating.value = false
  }
}

async function settle(row) {
  try {
    await ElMessageBox.confirm(`确认已向 ${row.targetName} 发放 ${money(row.amount)}？`, '确认发放', { type: 'warning' })
  } catch (e) {
    return
  }
  await settleOne(row.id)
  ElMessage.success('已标记为已发放')
  load()
}

onMounted(() => {
  load()
  loadSummary()
})
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}

.tag {
  font-size: 10.5px;
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--pl);
  color: var(--p);
}

.tag.retoucher {
  background: var(--warml);
  color: #a86426;
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.bad {
  color: var(--bad);
}

.dim {
  color: var(--t3);
}
</style>
