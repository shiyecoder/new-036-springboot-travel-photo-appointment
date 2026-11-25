<template>
  <div>
    <div class="page-head">
      <h1>交付管理</h1>
      <p>待客户确认 → 已交付。未确认的成片只提供带水印预览，确认后才开放高清下载</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi warm">
        <div class="lb"><el-icon><Bell /></el-icon>待客户确认</div>
        <div class="vl">{{ stat.pending }}<em>单</em></div>
        <div class="sub">成片已上传，等客户验收</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><CircleCheck /></el-icon>已交付</div>
        <div class="vl">{{ stat.done }}<em>单</em></div>
        <div class="sub">客户已确认成片</div>
      </div>
      <div class="card kpi">
        <div class="lb"><el-icon><Download /></el-icon>累计交付成片</div>
        <div class="vl">{{ stat.photos }}<em>张</em></div>
        <div class="sub">已交付订单的精修总量</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><Timer /></el-icon>平均确认时长</div>
        <div class="vl">{{ stat.days }}<em>天</em></div>
        <div class="sub">从提交成片到客户确认</div>
      </div>
    </div>

    <div class="card mt14">
      <el-tabs v-model="tab" @tab-change="onTab">
        <el-tab-pane label="待客户确认" name="2" />
        <el-tab-pane label="已交付" name="3" />
      </el-tabs>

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
        <el-table-column prop="customerName" label="客户" width="100" />
        <el-table-column prop="retoucherName" label="修图师" width="100">
          <template #default="{ row }">{{ row.retoucherName || '—' }}</template>
        </el-table-column>
        <el-table-column label="精修" width="84" align="center">
          <template #default="{ row }"><span class="num">{{ row.photoCount }}</span> 张</template>
        </el-table-column>
        <el-table-column label="提交成片" width="140">
          <template #default="{ row }">{{ fmt(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="确认交付" width="140">
          <template #default="{ row }">{{ row.deliverTime ? fmt(row.deliverTime) : '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="taskType(row.status)">{{ taskText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="preview(row)">查看成片</el-button>
            <el-button
              v-if="row.status === 3"
              link
              type="success"
              size="small"
              :disabled="!(row.finalPhotos || []).length"
              @click="download(row)"
            >
              下载
            </el-button>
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

    <el-dialog v-model="dlg" title="成片预览" width="700px">
      <div class="htip">
        {{ cur.orderNo }} · {{ cur.customerName }} ·
        <span v-if="cur.status === 3">已交付，以下为高清无水印成片</span>
        <span v-else style="color: var(--warn)">客户尚未确认，以下为带水印预览</span>
      </div>
      <div v-if="(cur.photos || []).length" class="shot-grid">
        <div v-for="(p, i) in cur.photos" :key="i" class="shot" :class="{ wm: cur.status !== 3 }">
          <img :src="p" :alt="'成片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">暂无成片</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Bell, CircleCheck, Download, Timer } from '@element-plus/icons-vue'
import { pageRetouch } from '../api'
import { taskText, taskType } from '../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const loading = ref(false)
const tab = ref('2')
const rows = ref([])
const total = ref(0)
const dlg = ref(false)
const cur = reactive({ photos: [] })
const stat = reactive({ pending: 0, done: 0, photos: 0, days: 0 })

const q = reactive({ page: 1, size: 8 })

async function load() {
  loading.value = true
  try {
    const res = await pageRetouch({ page: q.page, size: q.size, status: Number(tab.value) })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadStat() {
  const [a, b] = await Promise.all([
    pageRetouch({ page: 1, size: 100, status: 2 }),
    pageRetouch({ page: 1, size: 100, status: 3 })
  ])
  const pending = a.data.records || []
  const done = b.data.records || []
  stat.pending = a.data.total || 0
  stat.done = b.data.total || 0
  stat.photos = done.reduce((s, x) => s + (x.photoCount || 0), 0)
  const gaps = done
    .filter((x) => x.submitTime && x.deliverTime)
    .map((x) => (new Date(x.deliverTime) - new Date(x.submitTime)) / 86400000)
  stat.days = gaps.length ? (gaps.reduce((x, y) => x + y, 0) / gaps.length).toFixed(1) : 0
  if (!pending.length && done.length && tab.value === '2') {
    tab.value = '3'
    reload()
  }
}

function reload() {
  q.page = 1
  load()
}

function onTab() {
  reload()
}

function preview(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  dlg.value = true
}

function download(row) {
  const list = row.finalPhotos || []
  if (!list.length) {
    ElMessage.warning('暂无可下载的高清成片')
    return
  }
  list.forEach((url, i) => {
    const a = document.createElement('a')
    a.href = url
    a.download = `${row.orderNo}-${i + 1}.jpg`
    a.target = '_blank'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
  })
  ElMessage.success(`已开始下载 ${list.length} 张成片`)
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

.htip {
  font-size: 12.5px;
  color: var(--t2);
  background: #fdfcfa;
  border: 1px solid var(--line2);
  border-radius: 8px;
  padding: 9px 12px;
  margin-bottom: 12px;
}
</style>
