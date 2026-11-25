<template>
  <div>
    <div class="page-head">
      <h1>修片任务</h1>
      <p>按 25 元/张计件；前 2 次返工免费，第 3 次起每次 50 元从结算中扣除</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="refreshAll">刷新</el-button>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi warm">
        <div class="lb"><el-icon><Bell /></el-icon>待领取</div>
        <div class="vl">{{ stat.todo }}<em>单</em></div>
        <div class="sub">先到先得，领取后进入修图中</div>
      </div>
      <div class="card kpi">
        <div class="lb"><el-icon><MagicStick /></el-icon>进行中</div>
        <div class="vl">{{ stat.doing }}<em>单</em></div>
        <div class="sub">含返工重做</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><View /></el-icon>待客户确认</div>
        <div class="vl">{{ stat.wait }}<em>单</em></div>
        <div class="sub">已提交成片</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><Money /></el-icon>累计计件</div>
        <div class="vl">{{ money(stat.pay) }}</div>
        <div class="sub">已完成 {{ stat.done }} 单 × 25 元/张</div>
      </div>
    </div>

    <div class="card mt14">
      <div class="filters">
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option v-for="(t, v) in taskMap" :key="v" :label="t" :value="Number(v)" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="q.status = null; reload()">重置</el-button>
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
        <el-table-column label="返工" width="86" align="center">
          <template #default="{ row }">
            <span class="num" :class="{ bad: row.reworkCount > 2 }">{{ row.reworkCount || 0 }}</span> 次
          </template>
        </el-table-column>
        <el-table-column label="进度" width="140">
          <template #default="{ row }">
            <div class="bar"><i :class="barClass(row.status)" :style="{ width: taskProgress(row.status) + '%' }"></i></div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="94">
          <template #default="{ row }">
            <span class="pill" :class="taskType(row.status)">{{ taskText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" size="small" @click="claim(row)">领取</el-button>
            <el-button
              v-if="row.status === 1 || row.status === 4"
              link
              type="primary"
              size="small"
              @click="openUpload(row)"
            >
              上传成片
            </el-button>
            <el-button link size="small" @click="preview(row)">预览</el-button>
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

    <el-dialog v-model="upDlg" title="上传成片" width="660px" destroy-on-close>
      <div class="htip">
        订单 <b class="num">{{ cur.orderNo }}</b> · 精修 <b>{{ cur.photoCount }}</b> 张。
        上传后客户看到的是带水印预览，确认后才开放高清成片。
      </div>
      <el-upload drag multiple :show-file-list="false" :http-request="onUpload" accept="image/*">
        <el-icon class="upico"><UploadFilled /></el-icon>
        <div class="upt">拖拽成片到此处，或点击选择（可多选）</div>
        <div class="upt2">建议本次上传的成片张数与精修张数一致</div>
      </el-upload>
      <div class="uplist" v-if="shots.length">
        <div v-for="(u, i) in shots" :key="i" class="ui wm">
          <img :src="u" alt="成片" />
          <el-icon class="del" @click="shots.splice(i, 1)"><Close /></el-icon>
        </div>
      </div>
      <div v-else class="empty">尚未选择成片</div>
      <template #footer>
        <span class="cnt">已选 {{ shots.length }} 张</span>
        <el-button @click="upDlg = false">取消</el-button>
        <el-button type="primary" :disabled="!shots.length" :loading="uploading" @click="doUpload">提交给客户确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pDlg" title="成片预览" width="700px">
      <div class="htip">
        {{ cur.orderNo }} ·
        <span v-if="cur.status === 3">客户已确认，高清成片已交付</span>
        <span v-else-if="cur.status === 2" style="color: var(--warn)">等待客户确认，当前为带水印预览</span>
        <span v-else>尚未提交成片</span>
      </div>
      <div v-if="(cur.photos || []).length" class="shot-grid">
        <div v-for="(p, i) in cur.photos" :key="i" class="shot" :class="{ wm: cur.status !== 3 }">
          <img :src="p" :alt="'成片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">还没有成片</div>
      <div v-if="cur.reworkReason" class="divider"></div>
      <div v-if="cur.reworkReason" class="kv">
        <span class="k" style="color: var(--bad)">返工原因</span>
        <span class="v">{{ cur.reworkReason }}</span>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Bell, MagicStick, View, Money, UploadFilled, Close } from '@element-plus/icons-vue'
import { pageRetouch, claimTask, uploadRetouch, uploadFile } from '../api'
import { money, taskText, taskType, taskProgress } from '../utils/format'

const taskMap = { 0: '待领取', 1: '修图中', 2: '待确认', 3: '已确认', 4: '返工中' }

const loading = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const upDlg = ref(false)
const pDlg = ref(false)
const cur = reactive({ photos: [] })
const shots = ref([])
const stat = reactive({ todo: 0, doing: 0, wait: 0, done: 0, pay: 0 })

const q = reactive({ page: 1, size: 8, status: null })

function barClass(status) {
  return { 0: '', 1: '', 2: 'warm', 3: 'ok', 4: 'bad' }[status] || ''
}

async function load() {
  loading.value = true
  try {
    const res = await pageRetouch({
      page: q.page,
      size: q.size,
      status: q.status === null || q.status === '' ? undefined : q.status
    })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadStat() {
  const res = await pageRetouch({ page: 1, size: 100 })
  const list = res.data.records || []
  stat.todo = list.filter((x) => x.status === 0).length
  stat.doing = list.filter((x) => x.status === 1 || x.status === 4).length
  stat.wait = list.filter((x) => x.status === 2).length
  const done = list.filter((x) => x.status === 3)
  stat.done = done.length
  stat.pay = done.reduce((s, x) => s + (x.photoCount || 0) * 25, 0).toFixed(2)
}

function reload() {
  q.page = 1
  load()
}

function refreshAll() {
  load()
  loadStat()
}

async function claim(row) {
  await claimTask(row.id)
  ElMessage.success('已领取，记得在客户催之前提交成片')
  refreshAll()
}

function openUpload(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  shots.value = []
  upDlg.value = true
}

function preview(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  pDlg.value = true
}

async function onUpload({ file }) {
  const res = await uploadFile(file, 'retouch')
  shots.value.push(res.data.url)
}

async function doUpload() {
  uploading.value = true
  try {
    await uploadRetouch(cur.id, shots.value, shots.value)
    ElMessage.success('成片已提交，等待客户确认')
    upDlg.value = false
    refreshAll()
  } finally {
    uploading.value = false
  }
}

onMounted(refreshAll)
</script>

<style scoped>
.kb .kpi {
  padding: 13px 16px;
}

.bad {
  color: var(--bad);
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

.upico {
  font-size: 34px;
  color: var(--t3);
  margin-top: 12px;
}

.upt {
  font-size: 13px;
  color: var(--t2);
  margin-top: 6px;
}

.upt2 {
  font-size: 11.5px;
  color: var(--t3);
  margin: 4px 0 12px;
}

.uplist {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  margin-top: 12px;
}

.uplist .ui {
  position: relative;
  aspect-ratio: 4/3;
  border-radius: 7px;
  overflow: hidden;
  background: var(--pl);
}

.uplist .ui img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.uplist .ui .del {
  position: absolute;
  right: 3px;
  top: 3px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: rgba(20, 24, 40, 0.6);
  color: #fff;
  font-size: 10px;
  cursor: pointer;
  z-index: 2;
}

.cnt {
  float: left;
  font-size: 12px;
  color: var(--t3);
  line-height: 32px;
}
</style>
