<template>
  <div>
    <div class="page-head">
      <h1>我的档期</h1>
      <p>{{ me.name }} · {{ me.city }} · 已被订单占用的日期不能改回可约</p>
      <div class="grow"></div>
      <el-date-picker v-model="month" type="month" value-format="YYYY-MM" placeholder="查看月份" style="width: 140px" @change="refreshAll" />
    </div>

    <div class="grid g4 kb">
      <div class="card kpi ok">
        <div class="lb"><el-icon><Calendar /></el-icon>本月可约</div>
        <div class="vl">{{ stat.free }}<em>天</em></div>
        <div class="sub">客户可在门户预约</div>
      </div>
      <div class="card kpi">
        <div class="lb"><el-icon><Lock /></el-icon>本月已定</div>
        <div class="vl">{{ stat.booked }}<em>天</em></div>
        <div class="sub">定金已付，档期锁定</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><Camera /></el-icon>本月拍摄单</div>
        <div class="vl">{{ stat.orders }}<em>单</em></div>
        <div class="sub">含待拍摄与已拍摄</div>
      </div>
      <div class="card kpi warm">
        <div class="lb"><el-icon><Star /></el-icon>我的评分</div>
        <div class="vl">{{ Number(me.rating || 5).toFixed(1) }}</div>
        <div class="sub">{{ me.style }} · {{ (me.workList || []).length }} 组作品</div>
      </div>
    </div>

    <div class="card mt14">
      <div class="card-h">
        <b>{{ month.replace('-', ' 年 ') }} 月排期</b>
        <span>点击可约 / 停用日期即可切换</span>
        <div class="grow"></div>
        <span class="lg"><i class="c0"></i>可约</span>
        <span class="lg"><i class="c1"></i>已定</span>
        <span class="lg"><i class="c2"></i>停用</span>
        <span class="lg"><i class="c3"></i>未排</span>
      </div>
      <div class="cal">
        <div v-for="w in ['一', '二', '三', '四', '五', '六', '日']" :key="w" class="wd">{{ w }}</div>
        <div
          v-for="(d, i) in cells"
          :key="i"
          class="day"
          :class="[d.status === null ? 'none' : 's' + d.status, { blank: !d.date, today: d.date === todayStr }]"
          @click="onDayClick(d)"
        >
          <template v-if="d.date">
            <span class="dn">{{ Number(d.date.slice(8)) }}</span>
            <span class="ds">{{ d.status === null ? '' : slotText(d.status) }}</span>
            <span v-if="d.customerName" class="dc">{{ d.customerName }}</span>
          </template>
        </div>
      </div>
    </div>

    <div class="card mt14">
      <div class="card-h"><b>档期明细</b><span>共 {{ total }} 天</span></div>
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="拍摄日期" width="120">
          <template #default="{ row }"><span class="num">{{ row.shootDate }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="pill" :class="slotType(row.status)">{{ slotText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="客户" width="120">
          <template #default="{ row }">{{ row.customerName || '—' }}</template>
        </el-table-column>
        <el-table-column label="关联订单" min-width="180">
          <template #default="{ row }">
            <span v-if="row.orderNo" class="num">{{ row.orderNo }}</span>
            <span v-else class="dim">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" align="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" :disabled="row.status === 0 || !!row.orderId" @click="setStatus(row, 0)">
              设为可约
            </el-button>
            <el-button link type="warning" size="small" :disabled="row.status === 2 || !!row.orderId" @click="setStatus(row, 2)">
              停用
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page"
        v-model:page-size="q.size"
        :total="total"
        :page-sizes="[10, 20, 31]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="reload"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, Lock, Camera, Star } from '@element-plus/icons-vue'
import { mySlots, slotCalendar, setSlotStatus, myPhotographer, pageOrder } from '../api'
import { slotText, slotType, today, currentMonth } from '../utils/format'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const cal = ref([])
const me = reactive({ workList: [] })
const stat = reactive({ free: 0, booked: 0, orders: 0 })
const month = ref(currentMonth())
const todayStr = today()

const q = reactive({ page: 1, size: 31 })

const cells = computed(() => {
  const [y, mm] = month.value.split('-').map(Number)
  const first = new Date(y, mm - 1, 1)
  const days = new Date(y, mm, 0).getDate()
  const offset = (first.getDay() + 6) % 7
  const map = {}
  cal.value.forEach((c) => {
    map[String(c.date).slice(0, 10)] = c
  })
  const list = []
  for (let i = 0; i < offset; i++) list.push({ date: null, status: null })
  for (let d = 1; d <= days; d++) {
    const key = `${y}-${String(mm).padStart(2, '0')}-${String(d).padStart(2, '0')}`
    const hit = map[key]
    list.push({ date: key, status: hit ? hit.status : null, customerName: hit ? hit.customerName : null })
  }
  while (list.length % 7 !== 0) list.push({ date: null, status: null })
  return list
})

async function load() {
  loading.value = true
  try {
    const res = await mySlots({ page: q.page, size: q.size, month: month.value })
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

async function loadCal() {
  if (!me.id) return
  const res = await slotCalendar({ photographerId: me.id, month: month.value })
  cal.value = res.data || []
  stat.free = cal.value.filter((c) => c.status === 0).length
  stat.booked = cal.value.filter((c) => c.status === 1).length
}

async function loadOrders() {
  const res = await pageOrder({ page: 1, size: 100 })
  const list = res.data.records || []
  stat.orders = list.filter((o) => o.status === 0 || o.status === 1).length
}

async function refreshAll() {
  reload()
  loadCal()
}

async function onDayClick(d) {
  if (!d.date) return
  const row = rows.value.find((r) => String(r.shootDate).slice(0, 10) === d.date)
  if (!row) {
    ElMessage.info('该日期尚未排期，请联系店长生成档期')
    return
  }
  if (row.orderId) {
    ElMessage.warning('该日期已被订单占用，需先由店长取消订单才能释放')
    return
  }
  await setStatus(row, row.status === 2 ? 0 : 2)
}

async function setStatus(row, status) {
  await setSlotStatus(row.id, status)
  ElMessage.success('档期状态已更新')
  load()
  loadCal()
}

onMounted(async () => {
  const res = await myPhotographer()
  Object.assign(me, res.data || {})
  load()
  loadCal()
  loadOrders()
})
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}

.lg {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--t3);
  margin-left: 10px;
}

.lg i {
  width: 8px;
  height: 8px;
  border-radius: 2px;
  display: inline-block;
}

.c0 {
  background: var(--ok);
}
.c1 {
  background: var(--p);
}
.c2 {
  background: #b9b3a7;
}
.c3 {
  background: var(--line);
}

.cal {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6px;
}

.wd {
  text-align: center;
  font-size: 11px;
  color: var(--t3);
  padding-bottom: 2px;
}

.day {
  height: 64px;
  border-radius: 8px;
  border: 1px solid var(--line2);
  background: #fdfcfa;
  padding: 6px 7px;
  cursor: pointer;
  position: relative;
  transition: border-color 0.15s ease;
}

.day:hover {
  border-color: var(--p);
}

.day.blank {
  background: transparent;
  border: none;
  cursor: default;
}

.day .dn {
  font-size: 12.5px;
  color: var(--t1);
  font-variant-numeric: tabular-nums;
}

.day .ds {
  display: block;
  font-size: 10.5px;
  margin-top: 2px;
}

.day .dc {
  display: block;
  font-size: 10px;
  color: var(--t3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.day.s0 {
  background: var(--okl);
  border-color: #cfe8db;
}
.day.s0 .ds {
  color: #1e7a52;
}
.day.s1 {
  background: var(--pl);
  border-color: #ccd3e8;
}
.day.s1 .ds {
  color: var(--p);
}
.day.s2 {
  background: #f4f2ee;
}
.day.s2 .ds {
  color: var(--t3);
}

.day.today .dn {
  color: var(--warm);
  font-weight: 700;
}

.dim {
  color: var(--t3);
}
</style>
