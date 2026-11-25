<template>
  <div>
    <div class="page-head">
      <h1>修片派单</h1>
      <p>选片通过后自动生成任务；可指定修图师，也可由修图师自行领取</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option v-for="(t, v) in taskMap" :key="v" :label="t" :value="Number(v)" />
        </el-select>
        <el-select v-model="q.retoucherId" placeholder="全部修图师" clearable filterable @change="reload">
          <el-option v-for="r in retouchers" :key="r.id" :label="r.realName + '（' + r.username + '）'" :value="r.id" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="订单 / 套餐" min-width="210">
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
        <el-table-column prop="customerName" label="客户" width="96" />
        <el-table-column label="拍摄日" width="112">
          <template #default="{ row }"><span class="num">{{ row.shootDate }}</span></template>
        </el-table-column>
        <el-table-column label="精修张数" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.photoCount }}</span> 张</template>
        </el-table-column>
        <el-table-column label="修图师" width="120">
          <template #default="{ row }">
            <span v-if="row.retoucherName">{{ row.retoucherName }}</span>
            <span v-else class="dim">待派单</span>
          </template>
        </el-table-column>
        <el-table-column label="返工" width="90" align="center">
          <template #default="{ row }">
            <span class="num" :class="{ bad: row.reworkCount > 2 }">{{ row.reworkCount || 0 }}</span> 次
          </template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <div class="bar"><i :class="barClass(row.status)" :style="{ width: taskProgress(row.status) + '%' }"></i></div>
            <span class="pt">{{ taskProgress(row.status) }}%</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="taskType(row.status)">{{ taskText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0 || (row.status === 1 && !row.retoucherId)"
              link
              type="primary"
              size="small"
              @click="openAssign(row)"
            >
              派单
            </el-button>
            <el-button v-else link type="primary" size="small" @click="openView(row)">查看</el-button>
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

    <el-dialog v-model="dlg" title="指派修图师" width="460px" destroy-on-close>
      <div class="htip">
        订单 <b class="num">{{ cur.orderNo }}</b> · 精修 <b>{{ cur.photoCount }}</b> 张，按 25 元/张计件结算。
      </div>
      <el-form label-width="80px">
        <el-form-item label="修图师">
          <el-select v-model="retoucherId" placeholder="选择修图师" filterable style="width: 100%">
            <el-option v-for="r in retouchers" :key="r.id" :label="r.realName + '（' + r.username + '）'" :value="r.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :disabled="!retoucherId" @click="doAssign">确认派单</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="viewDlg" title="修片任务详情" width="640px">
      <div class="htip">
        {{ cur.orderNo }} · {{ cur.packageName }} · 客户 {{ cur.customerName }} · 拍摄日 {{ cur.shootDate }}
      </div>
      <div class="kv"><span class="k">修图师</span><span class="v">{{ cur.retoucherName || '待派单' }}</span></div>
      <div class="kv"><span class="k">精修张数</span><span class="v num">{{ cur.photoCount }} 张</span></div>
      <div class="kv"><span class="k">返工次数</span><span class="v num">{{ cur.reworkCount || 0 }} 次</span></div>
      <div class="kv" v-if="cur.reworkFee"><span class="k">返工费用</span><span class="v num amount">{{ money(cur.reworkFee) }}</span></div>
      <div class="kv" v-if="cur.reworkReason"><span class="k">返工原因</span><span class="v">{{ cur.reworkReason }}</span></div>
      <div class="divider"></div>
      <div class="card-h">
        <b>成片预览</b>
        <span v-if="cur.status !== 3">客户未确认，仅展示带水印预览</span>
        <span v-else>已确认，可下载高清成片</span>
      </div>
      <div v-if="(cur.photos || []).length" class="shot-grid">
        <div v-for="(p, i) in cur.photos" :key="i" class="shot" :class="{ wm: cur.status !== 3 }">
          <img :src="p" :alt="'成片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">修图师尚未上传成片</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { pageRetouch, assignTask, pageUser } from '../api'
import { money, taskText, taskType, taskProgress } from '../utils/format'

const taskMap = { 0: '待领取', 1: '修图中', 2: '待确认', 3: '已确认', 4: '返工中' }

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const retouchers = ref([])
const dlg = ref(false)
const viewDlg = ref(false)
const retoucherId = ref(null)
const cur = reactive({ photos: [] })

const q = reactive({ page: 1, size: 8, status: null, retoucherId: null })

function barClass(status) {
  return { 0: '', 1: '', 2: 'warm', 3: 'ok', 4: 'bad' }[status] || ''
}

async function load() {
  loading.value = true
  try {
    const res = await pageRetouch({
      page: q.page,
      size: q.size,
      status: q.status === null || q.status === '' ? undefined : q.status,
      retoucherId: q.retoucherId || undefined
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
  q.status = null
  q.retoucherId = null
  reload()
}

function openAssign(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  retoucherId.value = row.retoucherId || null
  dlg.value = true
}

function openView(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  viewDlg.value = true
}

async function doAssign() {
  await assignTask(cur.id, retoucherId.value)
  ElMessage.success('已派单，修图师可在任务列表中看到')
  dlg.value = false
  load()
}

onMounted(async () => {
  load()
  const res = await pageUser({ page: 1, size: 100, roleCode: 'retoucher' })
  retouchers.value = res.data.records || []
})
</script>

<style scoped>
.dim {
  color: var(--t3);
}

.bad {
  color: var(--bad);
  font-weight: 600;
}

.pt {
  font-size: 10.5px;
  color: var(--t3);
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.htip {
  font-size: 12.5px;
  color: var(--t2);
  background: #fdfcfa;
  border: 1px solid var(--line2);
  border-radius: 8px;
  padding: 9px 12px;
  margin-bottom: 12px;
  line-height: 1.7;
}
</style>
