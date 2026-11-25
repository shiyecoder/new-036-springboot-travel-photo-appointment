<template>
  <div class="portal-wrap">
    <div class="ph-head">
      <div>
        <h2>我的订单</h2>
        <p>拍完可在线选片，修完先看带水印预览，确认后下载高清成片</p>
      </div>
      <div class="grow"></div>
      <el-radio-group v-model="tab" size="default" @change="reload">
        <el-radio-button label="">全部</el-radio-button>
        <el-radio-button :label="0">待拍摄</el-radio-button>
        <el-radio-button :label="1">已拍摄</el-radio-button>
        <el-radio-button :label="3">修片中</el-radio-button>
        <el-radio-button :label="4">已交付</el-radio-button>
      </el-radio-group>
    </div>

    <div v-if="rows.length" class="olist mt14">
      <div v-for="o in rows" :key="o.id" class="ocard">
        <div class="oc-h">
          <span class="num dim">{{ o.orderNo }}</span>
          <span class="pill" :class="orderType(o.status)">{{ orderText(o.status) }}</span>
          <div class="grow"></div>
          <span class="dim">{{ fmt(o.createTime) }}</span>
        </div>
        <div class="oc-b">
          <img :src="o.packageCover" :alt="o.packageName" />
          <div class="oc-i">
            <b>{{ o.packageName }}</b>
            <span>{{ o.city }} · 拍摄日 {{ o.shootDate }} · 精修 {{ o.refinedCount }} 张</span>
            <span>摄影师 {{ o.photographerName }} · {{ payText(o.payStatus) }}</span>
          </div>
          <div class="oc-p">
            <div class="pr">{{ money(o.amount) }}</div>
            <div class="dep">已付定金 {{ money(o.deposit) }}</div>
          </div>
        </div>
        <div class="oc-f">
          <el-button size="small" @click="goProgress(o)">查看进度</el-button>
          <el-button v-if="o.status === 1 || o.status === 2" size="small" type="primary" @click="goSelect(o)">
            在线选片
          </el-button>
          <el-button v-if="o.status === 3" size="small" type="primary" @click="goProgress(o)">确认成片</el-button>
          <el-button v-if="o.status < 3" size="small" text type="danger" @click="cancel(o)">取消订单</el-button>
        </div>
      </div>

      <el-pagination
        v-model:current-page="q.page"
        v-model:page-size="q.size"
        :total="total"
        :page-sizes="[5, 10, 20]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="reload"
      />
    </div>
    <div v-else class="card mt14 empty">
      还没有订单，
      <router-link to="/p/packages" style="color: var(--p)">去看看旅拍套餐</router-link>
    </div>
  </div>
</template>

<script setup>
import { getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { myOrders, cancelOrder } from '../../api'
import { money, orderText, orderType, payText } from '../../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt
const router = useRouter()

const rows = ref([])
const total = ref(0)
const tab = ref('')
const q = reactive({ page: 1, size: 5 })

async function load() {
  const res = await myOrders({
    page: q.page,
    size: q.size,
    status: tab.value === '' ? undefined : tab.value
  })
  rows.value = res.data.records || []
  total.value = res.data.total || 0
}

function reload() {
  q.page = 1
  load()
}

function goProgress(o) {
  router.push('/p/progress/' + o.id)
}

function goSelect(o) {
  router.push('/p/select/' + o.id)
}

async function cancel(o) {
  let reason = ''
  try {
    const r = await ElMessageBox.prompt('取消后档期会释放，请填写取消原因', '取消订单', {
      type: 'warning',
      inputPlaceholder: '如：行程有变',
      inputValidator: (v) => (v && v.trim() ? true : '请填写原因')
    })
    reason = r.value
  } catch (e) {
    return
  }
  await cancelOrder(o.id, { reason })
  ElMessage.success('订单已取消，档期已释放')
  load()
}

onMounted(load)
</script>

<style scoped>
.ph-head {
  display: flex;
  align-items: flex-end;
  gap: 12px;
}

.ph-head h2 {
  font-size: 21px;
  font-weight: 600;
  margin: 0;
  color: var(--pd);
}

.ph-head p {
  font-size: 12.5px;
  color: var(--t3);
  margin: 6px 0 0;
}

.olist {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ocard {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 10px;
  box-shadow: var(--shadow);
  overflow: hidden;
}

.oc-h {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-bottom: 1px solid var(--line2);
  background: #fdfcfa;
  font-size: 12px;
}

.oc-b {
  display: flex;
  gap: 14px;
  padding: 14px 16px;
  align-items: center;
}

.oc-b img {
  width: 96px;
  height: 68px;
  border-radius: 8px;
  object-fit: cover;
  background: var(--pl);
  flex: 0 0 auto;
}

.oc-i {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.oc-i b {
  font-size: 14px;
  font-weight: 600;
}

.oc-i span {
  font-size: 12px;
  color: var(--t3);
}

.oc-p {
  text-align: right;
  flex: 0 0 auto;
}

.oc-p .pr {
  font-size: 19px;
  font-weight: 600;
  color: var(--warm);
  font-variant-numeric: tabular-nums;
}

.oc-p .dep {
  font-size: 11.5px;
  color: var(--t3);
  margin-top: 3px;
}

.oc-f {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 10px 16px;
  border-top: 1px solid var(--line2);
  background: #fdfcfa;
}

.dim {
  color: var(--t3);
}
</style>
