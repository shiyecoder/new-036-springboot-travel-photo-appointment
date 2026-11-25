<template>
  <div>
    <div class="page-head">
      <h1>选片审核</h1>
      <p>客户加选超过套餐精修张数 50% 时需店长确认，避免交付量失控</p>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi">
        <div class="lb"><el-icon><PictureFilled /></el-icon>选片记录</div>
        <div class="vl">{{ stat.total }}<em>条</em></div>
        <div class="sub">含已通过与已驳回</div>
      </div>
      <div class="card kpi warm">
        <div class="lb"><el-icon><Bell /></el-icon>待审核</div>
        <div class="vl">{{ stat.pending }}<em>条</em></div>
        <div class="sub">加选张数超阈值</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><Select /></el-icon>已通过</div>
        <div class="vl">{{ stat.pass }}<em>条</em></div>
        <div class="sub">通过后自动生成修片任务</div>
      </div>
      <div class="card kpi bad">
        <div class="lb"><el-icon><CloseBold /></el-icon>已驳回</div>
        <div class="vl">{{ stat.reject }}<em>条</em></div>
        <div class="sub">客户需重新选片</div>
      </div>
    </div>

    <div class="card mt14">
      <div class="filters">
        <el-select v-model="q.approveStatus" placeholder="全部审核状态" clearable @change="reload">
          <el-option label="无需审核" :value="0" />
          <el-option label="待店长审核" :value="1" />
          <el-option label="已通过" :value="2" />
          <el-option label="已驳回" :value="3" />
        </el-select>
        <el-input v-model="q.keyword" placeholder="订单号" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="订单号" width="170">
          <template #default="{ row }"><span class="num">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" width="100" />
        <el-table-column prop="packageName" label="套餐" min-width="190" show-overflow-tooltip />
        <el-table-column label="套餐精修" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.refinedCount }}</span> 张</template>
        </el-table-column>
        <el-table-column label="选中" width="84" align="center">
          <template #default="{ row }"><span class="num strong">{{ row.selectedCount }}</span> 张</template>
        </el-table-column>
        <el-table-column label="加选" width="84" align="center">
          <template #default="{ row }">
            <span class="num" :class="{ warn: row.extraCount > 0 }">{{ row.extraCount }}</span> 张
          </template>
        </el-table-column>
        <el-table-column label="加选费用" width="110" align="right">
          <template #default="{ row }">
            <span class="num amount">{{ money(row.extraFee) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="审核状态" width="130">
          <template #default="{ row }">
            <span class="pill" :class="approveType(row.approveStatus)">{{ approveText(row.approveStatus) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="140">
          <template #default="{ row }">{{ fmt(row.confirmTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <template v-if="row.approveStatus === 1">
              <el-button link type="success" size="small" @click="audit(row, true)">通过</el-button>
              <el-button link type="danger" size="small" @click="audit(row, false)">驳回</el-button>
            </template>
            <el-tooltip v-else-if="row.rejectReason" :content="row.rejectReason" placement="top">
              <el-button link size="small">驳回原因</el-button>
            </el-tooltip>
            <span v-else class="dim">已处理</span>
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
import { getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, PictureFilled, Bell, Select, CloseBold } from '@element-plus/icons-vue'
import { pageSelection, auditSelection } from '../api'
import { money, approveText, approveType } from '../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const stat = reactive({ total: 0, pending: 0, pass: 0, reject: 0 })

const q = reactive({ page: 1, size: 8, approveStatus: null, keyword: '' })

async function countAll() {
  const res = await pageSelection({ page: 1, size: 100 })
  const list = res.data.records || []
  stat.total = res.data.total || 0
  stat.pending = list.filter((x) => x.approveStatus === 1).length
  stat.pass = list.filter((x) => x.approveStatus === 2).length
  stat.reject = list.filter((x) => x.approveStatus === 3).length
}

async function load() {
  loading.value = true
  try {
    const res = await pageSelection({
      page: q.page,
      size: q.size,
      approveStatus: q.approveStatus === null || q.approveStatus === '' ? undefined : q.approveStatus,
      keyword: q.keyword || undefined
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
  q.approveStatus = null
  q.keyword = ''
  reload()
}

async function audit(row, pass) {
  let reason = ''
  if (!pass) {
    try {
      const r = await ElMessageBox.prompt(
        `订单 ${row.orderNo} 加选 ${row.extraCount} 张，驳回后客户需重新选片`,
        '驳回加选',
        { type: 'warning', inputPlaceholder: '请填写驳回原因', inputValidator: (v) => (v && v.trim() ? true : '请填写原因') }
      )
      reason = r.value
    } catch (e) {
      return
    }
  } else {
    try {
      await ElMessageBox.confirm(
        `通过后会自动生成修片任务（精修 ${row.selectedCount} 张，加选费用 ${money(row.extraFee)}），确定吗？`,
        '通过加选',
        { type: 'success' }
      )
    } catch (e) {
      return
    }
  }
  await auditSelection(row.id, { pass, reason })
  ElMessage.success(pass ? '已通过，修片任务已生成' : '已驳回，已退回客户重新选片')
  load()
  countAll()
}

onMounted(() => {
  load()
  countAll()
})
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.strong {
  font-weight: 600;
}

.warn {
  color: var(--warn);
  font-weight: 600;
}

.dim {
  color: var(--t3);
  font-size: 12px;
}
</style>
