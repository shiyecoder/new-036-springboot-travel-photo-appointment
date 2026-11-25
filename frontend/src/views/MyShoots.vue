<template>
  <div>
    <div class="page-head">
      <h1>我的拍摄单</h1>
      <p>拍摄完成后上传原片，客户即可在线选片；原片一经上传订单进入「已拍摄」</p>
      <div class="grow"></div>
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="grid g4 kb">
      <div class="card kpi warm">
        <div class="lb"><el-icon><Camera /></el-icon>待拍摄</div>
        <div class="vl">{{ stat.todo }}<em>单</em></div>
        <div class="sub">按拍摄日期临近排序</div>
      </div>
      <div class="card kpi ice">
        <div class="lb"><el-icon><Upload /></el-icon>待传原片</div>
        <div class="vl">{{ stat.upload }}<em>单</em></div>
        <div class="sub">已拍未传，客户无法选片</div>
      </div>
      <div class="card kpi ok">
        <div class="lb"><el-icon><PictureFilled /></el-icon>已交原片</div>
        <div class="vl">{{ stat.done }}<em>单</em></div>
        <div class="sub">客户选片中或已交付</div>
      </div>
      <div class="card kpi">
        <div class="lb"><el-icon><Money /></el-icon>单均金额</div>
        <div class="vl">{{ money(stat.avg) }}</div>
        <div class="sub">我的订单均值</div>
      </div>
    </div>

    <div class="card mt14">
      <div class="filters">
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option v-for="(t, v) in statusMap" :key="v" :label="t" :value="Number(v)" />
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
              <img :src="row.packageCover" :alt="row.packageName" />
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
        <el-table-column prop="city" label="城市" width="84" />
        <el-table-column label="精修" width="80" align="center">
          <template #default="{ row }"><span class="num">{{ row.refinedCount }}</span> 张</template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <span class="pill" :class="orderType(row.status)">{{ orderText(row.status) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0 || row.status === 1"
              link
              type="primary"
              size="small"
              @click="openUpload(row)"
            >
              上传原片
            </el-button>
            <el-button link type="primary" size="small" @click="openOriginals(row)">查看原片</el-button>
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

    <el-dialog v-model="upDlg" title="上传原片" width="600px" destroy-on-close>
      <div class="htip">
        订单 <b class="num">{{ cur.orderNo }}</b> · 客户 {{ cur.customerName }} · 拍摄日 {{ cur.shootDate }}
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
        <el-button type="primary" :disabled="!uploaded.length" :loading="uploading" @click="doUpload">确认上传</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="oDlg" title="原片列表" width="700px">
      <div class="htip">{{ cur.orderNo }} · 共 {{ originals.length }} 张原片</div>
      <div v-if="originals.length" class="shot-grid">
        <div v-for="(p, i) in originals" :key="p.id" class="shot" :class="{ on: p.isSelected === 1 }">
          <img :src="p.filePath" :alt="'原片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
          <span v-if="p.isSelected === 1" class="tick">✓</span>
        </div>
      </div>
      <div v-else class="empty">尚未上传原片</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Camera, Upload, PictureFilled, Money, UploadFilled, Close } from '@element-plus/icons-vue'
import { pageOrder, uploadOriginals, orderOriginals, uploadFile } from '../api'
import { money, orderText, orderType } from '../utils/format'

const statusMap = { 0: '待拍摄', 1: '已拍摄', 2: '选片中', 3: '修片中', 4: '已交付', 5: '已取消' }

const loading = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const upDlg = ref(false)
const oDlg = ref(false)
const cur = reactive({})
const uploaded = ref([])
const originals = ref([])
const stat = reactive({ todo: 0, upload: 0, done: 0, avg: 0 })

const q = reactive({ page: 1, size: 8, status: null })

async function load() {
  loading.value = true
  try {
    // 摄影师用后台订单接口，后端会按登录人自动过滤成「我负责的单」
    const res = await pageOrder({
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
  const res = await pageOrder({ page: 1, size: 100 })
  const list = res.data.records || []
  stat.todo = list.filter((o) => o.status === 0).length
  stat.upload = list.filter((o) => o.status === 1).length
  stat.done = list.filter((o) => o.status >= 2 && o.status !== 5).length
  const valid = list.filter((o) => o.status !== 5)
  stat.avg = valid.length
    ? (valid.reduce((s, o) => s + Number(o.amount || 0), 0) / valid.length).toFixed(2)
    : 0
}

function reload() {
  q.page = 1
  load()
}

function reset() {
  q.status = null
  reload()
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
    loadStat()
  } finally {
    uploading.value = false
  }
}

async function openOriginals(row) {
  Object.keys(cur).forEach((k) => delete cur[k])
  Object.assign(cur, row)
  const res = await orderOriginals(row.id)
  originals.value = res.data || []
  oDlg.value = true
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
