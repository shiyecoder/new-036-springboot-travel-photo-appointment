<template>
  <div>
    <div class="page-head">
      <h1>订单管理</h1>
      <p>{{ store.isManager ? '全部订单，含客户、套餐、档期与交付状态' : '我负责的拍摄单，可上传原片供客户在线选片' }}</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="订单号" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option v-for="(t, v) in statusMap" :key="v" :label="t" :value="Number(v)" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="订单" min-width="200">
          <template #default="{ row }">
            <div class="cell-t">
              <img :src="row.packageCover" :alt="row.packageName" />
              <div>
                <b class="num">{{ row.orderNo }}</b>
                <i>{{ row.packageName }}</i>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="customerName" label="客户" width="96" />
        <el-table-column prop="photographerName" label="摄影师" width="96" />
        <el-table-column label="拍摄日" width="112">
          <template #default="{ row }"><span class="num">{{ row.shootDate }}</span></template>
        </el-table-column>
        <el-table-column prop="city" label="城市" width="80" />
        <el-table-column label="金额" width="104" align="right">
          <template #default="{ row }">
            <span class="num amount">{{ money(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="定金" width="96" align="right">
          <template #default="{ row }"><span class="num dim">{{ money(row.deposit) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="orderType(row.status)">{{ orderText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="下单时间" width="140">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="store.isPhotographer && (row.status === 0 || row.status === 1)"
              link
              type="primary"
              size="small"
              @click="openUpload(row)"
            >
              传原片
            </el-button>
            <el-button
              v-else-if="store.isManager && row.status < 3"
              link
              type="danger"
              size="small"
              @click="cancel(row)"
            >
              取消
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

    <!-- 详情抽屉 -->
    <el-drawer v-model="drawer" title="订单详情" size="620px" destroy-on-close>
      <div v-if="cur.id" class="dt">
        <div class="dh">
          <div>
            <b class="num">{{ cur.orderNo }}</b>
            <span class="pill" :class="orderType(cur.status)">{{ orderText(cur.status) }}</span>
          </div>
          <span class="amount big">{{ money(cur.amount) }}</span>
        </div>

        <div class="grid g2 mt14">
          <div class="card flat">
            <div class="kv"><span class="k">客户</span><span class="v">{{ cur.customerName }} · {{ cur.customerPhone || '—' }}</span></div>
            <div class="kv"><span class="k">套餐</span><span class="v">{{ cur.packageName }}</span></div>
            <div class="kv"><span class="k">精修</span><span class="v">{{ cur.refinedCount }} 张</span></div>
            <div class="kv"><span class="k">摄影师</span><span class="v">{{ cur.photographerName }}</span></div>
            <div class="kv"><span class="k">拍摄日期</span><span class="v num">{{ cur.shootDate }}</span></div>
            <div class="kv"><span class="k">城市</span><span class="v">{{ cur.city }}</span></div>
          </div>
          <div class="card flat">
            <div class="kv"><span class="k">订单金额</span><span class="v num amount">{{ money(cur.amount) }}</span></div>
            <div class="kv"><span class="k">已付定金</span><span class="v num">{{ money(cur.deposit) }}</span></div>
            <div class="kv"><span class="k">待付尾款</span><span class="v num">{{ money(cur.balance) }}</span></div>
            <div class="kv"><span class="k">支付状态</span><span class="v">{{ payText(cur.payStatus) }}</span></div>
            <div class="kv"><span class="k">下单时间</span><span class="v">{{ fmt(cur.createTime) }}</span></div>
            <div class="kv"><span class="k">交付时间</span><span class="v">{{ cur.deliverTime ? fmt(cur.deliverTime) : '—' }}</span></div>
          </div>
        </div>

        <div v-if="cur.remark || cur.cancelReason" class="card flat mt14">
          <div v-if="cur.remark" class="kv"><span class="k">客户备注</span><span class="v">{{ cur.remark }}</span></div>
          <div v-if="cur.cancelReason" class="kv"><span class="k">取消原因</span><span class="v" style="color: var(--bad)">{{ cur.cancelReason }}</span></div>
        </div>

        <div class="card flat mt14">
          <div class="card-h"><b>流转进度</b><span>共 {{ (progress.steps || []).length }} 个环节</span></div>
          <ul class="tl">
            <li v-for="(s, i) in progress.steps || []" :key="i" :class="{ done: s.done, cur: s.done && i === lastDone }">
              <b>{{ s.name }}</b>
              <i>{{ s.time ? fmt(s.time) : '待进行' }}</i>
              <p>{{ s.desc }}</p>
            </li>
          </ul>
        </div>

        <div v-if="cur.selection" class="card flat mt14">
          <div class="card-h"><b>选片情况</b><span>{{ approveText(cur.selection.approveStatus) }}</span></div>
          <div class="kv"><span class="k">选中张数</span><span class="v num">{{ cur.selection.selectedCount }} 张</span></div>
          <div class="kv"><span class="k">加选张数</span><span class="v num">{{ cur.selection.extraCount }} 张</span></div>
          <div class="kv"><span class="k">加选费用</span><span class="v num amount">{{ money(cur.selection.extraFee) }}</span></div>
          <div class="kv" v-if="cur.selection.rejectReason"><span class="k">驳回原因</span><span class="v">{{ cur.selection.rejectReason }}</span></div>
        </div>

        <div v-if="cur.retouch" class="card flat mt14">
          <div class="card-h"><b>修片任务</b><span>{{ taskText(cur.retouch.status) }}</span></div>
          <div class="kv"><span class="k">修图师</span><span class="v">{{ cur.retouch.retoucherName || '待派单' }}</span></div>
          <div class="kv"><span class="k">精修张数</span><span class="v num">{{ cur.retouch.photoCount }} 张</span></div>
          <div class="kv"><span class="k">返工次数</span><span class="v num">{{ cur.retouch.reworkCount || 0 }} 次</span></div>
          <div class="kv" v-if="cur.retouch.reworkFee"><span class="k">返工费用</span><span class="v num amount">{{ money(cur.retouch.reworkFee) }}</span></div>
        </div>
      </div>
    </el-drawer>

    <!-- 上传原片 -->
    <el-dialog v-model="upDlg" title="上传原片" width="600px" destroy-on-close>
      <div class="htip">
        订单 <b class="num">{{ cur.orderNo }}</b> · 客户 {{ cur.customerName }}，上传后订单自动进入「已拍摄」，客户即可在线选片。
      </div>
      <el-upload drag multiple :show-file-list="false" :http-request="onUploadPhoto" accept="image/*">
        <el-icon class="upico"><UploadFilled /></el-icon>
        <div class="upt">拖拽图片到此处，或点击选择（可多选）</div>
        <div class="upt2">支持 JPG / PNG / WEBP，单张不超过 10MB</div>
      </el-upload>
      <div class="uplist" v-if="uploaded.length">
        <div v-for="(u, i) in uploaded" :key="i" class="ui">
          <img :src="u" alt="原片" />
          <el-icon class="del" @click="uploaded.splice(i, 1)"><Close /></el-icon>
        </div>
      </div>
      <div v-else class="empty">尚未选择图片</div>
      <template #footer>
        <span class="cnt">已选 {{ uploaded.length }} 张</span>
        <el-button @click="upDlg = false">取消</el-button>
        <el-button type="primary" :disabled="!uploaded.length" :loading="uploading" @click="doUpload">
          确认上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, UploadFilled, Close } from '@element-plus/icons-vue'
import {
  pageOrder,
  getOrder,
  orderProgress,
  cancelOrder,
  uploadOriginals,
  uploadFile
} from '../api'
import { store } from '../store/user'
import { money, orderText, orderType, payText, taskText, approveText } from '../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const statusMap = { 0: '待拍摄', 1: '已拍摄', 2: '选片中', 3: '修片中', 4: '已交付', 5: '已取消' }

const loading = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const drawer = ref(false)
const upDlg = ref(false)
const cur = reactive({})
const progress = reactive({ steps: [] })
const uploaded = ref([])

const q = reactive({ page: 1, size: 8, keyword: '', status: null })

const lastDone = computed(() => {
  const list = progress.steps || []
  let idx = -1
  list.forEach((s, i) => {
    if (s.done) idx = i
  })
  return idx
})

async function load() {
  loading.value = true
  try {
    const res = await pageOrder({
      page: q.page,
      size: q.size,
      keyword: q.keyword || undefined,
      status: q.status === null || q.status === '' ? undefined : q.status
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
  q.keyword = ''
  q.status = null
  reload()
}

async function openDetail(row) {
  const res = await getOrder(row.id)
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, res.data)
  drawer.value = true
  const p = await orderProgress(row.id)
  progress.steps = p.data.steps || []
}

function openUpload(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  uploaded.value = []
  upDlg.value = true
}

async function onUploadPhoto({ file }) {
  const res = await uploadFile(file, 'original')
  uploaded.value.push(res.data.url)
}

async function doUpload() {
  uploading.value = true
  try {
    const res = await uploadOriginals(cur.id, uploaded.value)
    ElMessage.success(`已上传 ${res.data.added} 张原片，订单共 ${res.data.total} 张`)
    upDlg.value = false
    load()
  } finally {
    uploading.value = false
  }
}

async function cancel(row) {
  let reason = ''
  try {
    const r = await ElMessageBox.prompt('请填写取消原因（会同步释放档期）', '取消订单', {
      type: 'warning',
      inputPlaceholder: '如：客户临时改期',
      inputValidator: (v) => (v && v.trim() ? true : '请填写原因')
    })
    reason = r.value
  } catch (e) {
    return
  }
  await cancelOrder(row.id, { reason })
  ElMessage.success('订单已取消，档期已释放')
  load()
}

onMounted(load)
</script>

<style scoped>
.amount {
  color: var(--warm);
  font-weight: 600;
}

.amount.big {
  font-size: 19px;
}

.dim {
  color: var(--t3);
}

.dh {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px dashed var(--line);
  padding-bottom: 12px;
}

.dh b {
  font-size: 14.5px;
  margin-right: 8px;
}

.card.flat {
  box-shadow: none;
  background: #fdfcfa;
}

.htip {
  font-size: 12.5px;
  color: var(--t2);
  background: var(--pl);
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
  grid-template-columns: repeat(6, 1fr);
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
}

.cnt {
  float: left;
  font-size: 12px;
  color: var(--t3);
  line-height: 32px;
}
</style>
