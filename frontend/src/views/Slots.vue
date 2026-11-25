<template>
  <div>
    <div class="page-head">
      <h1>档期管理</h1>
      <p>按天占用，定金支付即锁定；已被订单占用的档期不能改回可约</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openBatch">批量排期</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="q.photographerId" placeholder="选择摄影师看月历" clearable filterable @change="onPhotographer">
          <el-option v-for="p in photographers" :key="p.id" :label="p.name + '（' + p.city + '）'" :value="p.id" />
        </el-select>
        <el-date-picker v-model="q.month" type="month" placeholder="排期月份" value-format="YYYY-MM" @change="onMonth" />
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option label="可约" :value="0" />
          <el-option label="已定" :value="1" />
          <el-option label="停用" :value="2" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <!-- 月历：只在选了摄影师时出现 -->
    <div v-if="q.photographerId" class="card mt14">
      <div class="card-h">
        <b>{{ monthTitle }}</b>
        <span>点击日期可切换可约 / 停用</span>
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
        <el-table-column prop="photographerName" label="摄影师" width="120" />
        <el-table-column prop="city" label="城市" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="slotType(row.status)">{{ slotText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="关联订单" width="180">
          <template #default="{ row }">
            <span v-if="row.orderNo" class="num">{{ row.orderNo }}</span>
            <span v-else class="dim">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" width="110">
          <template #default="{ row }">{{ row.customerName || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="180" align="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" :disabled="row.status === 0" @click="setStatus(row, 0)">设为可约</el-button>
            <el-button link type="warning" size="small" :disabled="row.status === 2" @click="setStatus(row, 2)">停用</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="q.page"
        v-model:page-size="q.size"
        :total="total"
        :page-sizes="[8, 20, 40]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="load"
        @size-change="reload"
      />
    </div>

    <el-dialog v-model="dlg" title="批量排期" width="520px" destroy-on-close>
      <el-form ref="batchRef" :model="batch" :rules="batchRules" label-width="90px">
        <el-form-item label="摄影师" prop="photographerId">
          <el-select v-model="batch.photographerId" placeholder="选择摄影师" filterable style="width: 100%">
            <el-option v-for="p in photographers" :key="p.id" :label="p.name + '（' + p.city + '）'" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期区间" prop="range">
          <el-date-picker
            v-model="batch.range"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="初始状态">
          <el-radio-group v-model="batch.status">
            <el-radio :value="0">可约</el-radio>
            <el-radio :value="2">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <span class="tip">已存在的日期会跳过，不会覆盖已锁定档期；单次最多 120 天。</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doBatch">生成档期</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageSlot, slotCalendar, batchSlot, setSlotStatus, pagePhotographer } from '../api'
import { slotText, slotType, today, currentMonth } from '../utils/format'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const photographers = ref([])
const cal = ref([])
const dlg = ref(false)
const batchRef = ref(null)
const todayStr = today()

const q = reactive({ page: 1, size: 20, photographerId: null, status: null, month: currentMonth() })
const batch = reactive({ photographerId: null, range: [], status: 0 })

const batchRules = {
  photographerId: [{ required: true, message: '请选择摄影师', trigger: 'change' }],
  range: [{ required: true, message: '请选择日期区间', trigger: 'change' }]
}

const monthTitle = computed(() => (q.month || currentMonth()).replace('-', ' 年 ') + ' 月')

/** 生成 6 行 × 7 列的月历格子（周一起始） */
const cells = computed(() => {
  const m = q.month || currentMonth()
  const [y, mm] = m.split('-').map(Number)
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
    const res = await pageSlot({
      page: q.page,
      size: q.size,
      photographerId: q.photographerId || undefined,
      status: q.status === null || q.status === '' ? undefined : q.status,
      month: q.month || undefined
    })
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

function reset() {
  q.photographerId = null
  q.status = null
  q.month = currentMonth()
  cal.value = []
  reload()
}

async function loadCal() {
  if (!q.photographerId) {
    cal.value = []
    return
  }
  const res = await slotCalendar({ photographerId: q.photographerId, month: q.month || currentMonth() })
  cal.value = res.data || []
}

function onPhotographer() {
  q.page = 1
  load()
  loadCal()
}

function onMonth() {
  q.page = 1
  load()
  loadCal()
}

function openBatch() {
  batch.photographerId = q.photographerId
  batch.range = []
  batch.status = 0
  dlg.value = true
}

async function doBatch() {
  const ok = await batchRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    const res = await batchSlot({
      photographerId: batch.photographerId,
      from: batch.range[0],
      to: batch.range[1],
      status: batch.status
    })
    ElMessage.success(`已生成 ${res.data.created} 天档期，跳过 ${res.data.skipped} 天（已存在）`)
    dlg.value = false
    if (batch.photographerId === q.photographerId) loadCal()
    load()
  } finally {
    saving.value = false
  }
}

async function setStatus(row, status) {
  try {
    await ElMessageBox.confirm(
      status === 2 ? '停用后客户将无法预约该日期，确定吗？' : '将档期恢复为可约状态？',
      '确认',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  await setSlotStatus(row.id, status)
  ElMessage.success('档期状态已更新')
  load()
  loadCal()
}

async function onDayClick(d) {
  if (!d.date) return
  const row = rows.value.find((r) => String(r.shootDate).slice(0, 10) === d.date)
  if (!row) {
    ElMessage.info('该日期尚未排期，可用「批量排期」生成')
    return
  }
  if (row.orderId) {
    ElMessage.warning('该日期已被订单占用，如需释放请先取消订单')
    return
  }
  try {
    await ElMessageBox.confirm(
      `${d.date} 当前为「${slotText(row.status)}」，是否切换为「${row.status === 2 ? '可约' : '停用'}」？`,
      '修改档期',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  await setSlotStatus(row.id, row.status === 2 ? 0 : 2)
  ElMessage.success('已更新')
  load()
  loadCal()
}

onMounted(async () => {
  load()
  const res = await pagePhotographer({ page: 1, size: 100 })
  photographers.value = res.data.records || []
})
</script>

<style scoped>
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
  height: 62px;
  border-radius: 8px;
  border: 1px solid var(--line2);
  background: #fdfcfa;
  padding: 6px 7px;
  cursor: pointer;
  transition: border-color 0.15s ease;
  position: relative;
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
  font-variant-numeric: tabular-nums;
  color: var(--t1);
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

.day.today::after {
  content: '';
  position: absolute;
  right: 7px;
  top: 8px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--warm);
}

.dim {
  color: var(--t3);
}

.tip {
  font-size: 11.5px;
  color: var(--t3);
  line-height: 1.7;
}
</style>
