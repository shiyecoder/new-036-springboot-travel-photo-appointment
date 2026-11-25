<template>
  <div class="portal-wrap">
    <div class="crumb">
      <router-link to="/p/orders">我的订单</router-link>
      <el-icon><ArrowRight /></el-icon>
      <b>修片进度</b>
    </div>

    <div class="card mt14 head">
      <div>
        <b class="num">{{ order.orderNo }}</b>
        <span class="pill" :class="orderType(order.status)">{{ orderText(order.status) }}</span>
        <div class="sub">
          {{ order.packageName }} · {{ order.city }} · 拍摄日 {{ order.shootDate }} · 摄影师 {{ order.photographerName }}
        </div>
      </div>
      <div class="grow"></div>
      <div class="pr">{{ money(order.amount) }}<em>已付定金 {{ money(order.deposit) }}</em></div>
    </div>

    <div class="grid g23 mt14">
      <div class="card">
        <div class="card-h"><b>订单流转</b><span>共 {{ (progress.steps || []).length }} 个环节</span></div>
        <ul class="tl">
          <li v-for="(s, i) in progress.steps || []" :key="i" :class="{ done: s.done, cur: s.done && i === lastDone }">
            <b>{{ s.name }}</b>
            <i>{{ s.time ? fmt(s.time) : '待进行' }}</i>
            <p>{{ s.desc }}</p>
          </li>
        </ul>
      </div>

      <div>
        <div class="card">
          <div class="card-h">
            <b>选片与加选</b>
            <span>{{ order.selection ? approveText(order.selection.approveStatus) : '尚未选片' }}</span>
          </div>
          <div v-if="order.selection">
            <div class="kv"><span class="k">套餐精修</span><span class="v num">{{ order.refinedCount }} 张</span></div>
            <div class="kv"><span class="k">选中张数</span><span class="v num">{{ order.selection.selectedCount }} 张</span></div>
            <div class="kv"><span class="k">加选张数</span><span class="v num">{{ order.selection.extraCount }} 张</span></div>
            <div class="kv"><span class="k">加选费用</span><span class="v num amount">{{ money(order.selection.extraFee) }}</span></div>
            <div v-if="order.selection.rejectReason" class="kv">
              <span class="k">驳回原因</span><span class="v" style="color: var(--bad)">{{ order.selection.rejectReason }}</span>
            </div>
          </div>
          <div v-else class="empty">摄影师上传原片后即可在线选片</div>
          <el-button v-if="order.status === 1 || order.status === 2" size="small" type="primary" plain style="width: 100%; margin-top: 6px" @click="goSelect">
            去选片
          </el-button>
        </div>

        <div class="card mt14">
          <div class="card-h"><b>费用</b></div>
          <div class="kv"><span class="k">订单金额</span><span class="v num amount">{{ money(order.amount) }}</span></div>
          <div class="kv"><span class="k">已付定金</span><span class="v num">{{ money(order.deposit) }}</span></div>
          <div class="kv"><span class="k">待付尾款</span><span class="v num">{{ money(order.balance) }}</span></div>
          <div class="kv" v-if="order.retouch && order.retouch.reworkFee">
            <span class="k">返工费用</span><span class="v num amount">{{ money(order.retouch.reworkFee) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 成片区 -->
    <div v-if="order.retouch" class="card mt14">
      <div class="card-h">
        <b>我的成片</b>
        <span v-if="order.retouch.status === 3">已交付，高清无水印</span>
        <span v-else-if="order.retouch.status === 2" style="color: var(--warn)">带水印预览，确认后才给高清成片</span>
        <span v-else>修图师制作中</span>
        <div class="grow"></div>
        <template v-if="order.retouch.status === 2">
          <el-button size="small" type="primary" :loading="confirming" @click="confirmPass">确认成片并下载</el-button>
          <el-button size="small" plain @click="confirmRework">申请返工</el-button>
        </template>
        <el-button v-else-if="order.retouch.status === 3" size="small" type="primary" @click="download">下载高清成片</el-button>
      </div>

      <div v-if="photos.length" class="shot-grid">
        <div v-for="(p, i) in photos" :key="i" class="shot" :class="{ wm: order.retouch.status !== 3 }">
          <img :src="p" :alt="'成片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">修图师还没提交成片，预计 7 个工作日内完成</div>

      <div v-if="order.retouch.reworkCount" class="rework">
        <el-icon><Warning /></el-icon>
        已返工 <b>{{ order.retouch.reworkCount }}</b> 次
        <span v-if="order.retouch.reworkReason">· 最近原因：{{ order.retouch.reworkReason }}</span>
        <span v-if="Number(order.retouch.reworkFee) > 0">· 产生返工费用 {{ money(order.retouch.reworkFee) }}（前 2 次免费）</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight, Warning } from '@element-plus/icons-vue'
import { getOrder, orderProgress, confirmRetouch } from '../../api'
import { money, orderText, orderType, approveText } from '../../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt
const route = useRoute()
const router = useRouter()

const order = reactive({})
const progress = reactive({ steps: [] })
const confirming = ref(false)

const lastDone = computed(() => {
  let idx = -1
  ;(progress.steps || []).forEach((s, i) => {
    if (s.done) idx = i
  })
  return idx
})

const photos = computed(() => {
  const r = order.retouch
  if (!r) return []
  if (r.status === 3 && (r.finalPhotos || []).length) return r.finalPhotos
  return r.photos || []
})

function goSelect() {
  router.push('/p/select/' + order.id)
}

async function reload() {
  const id = Number(route.params.orderId)
  const [o, p] = await Promise.all([getOrder(id), orderProgress(id)])
  Object.keys(order).forEach((k) => delete order[k])
  Object.assign(order, o.data || {})
  progress.steps = p.data.steps || []
}

async function confirmPass() {
  try {
    await ElMessageBox.confirm(
      `确认后订单完成交付，共 ${(order.retouch.finalPhotos || []).length || order.retouch.photoCount} 张高清成片可下载。确定满意吗？`,
      '确认成片',
      { type: 'success' }
    )
  } catch (e) {
    return
  }
  confirming.value = true
  try {
    await confirmRetouch(order.retouch.id, { pass: true })
    ElMessage.success('已确认，成片已交付')
    await reload()
  } finally {
    confirming.value = false
  }
}

async function confirmRework() {
  let reason = ''
  try {
    const r = await ElMessageBox.prompt(
      '请说明需要调整的地方（前 2 次返工免费，第 3 次起每次 50 元）',
      '申请返工',
      {
        type: 'warning',
        inputPlaceholder: '如：肤色偏黄、背景杂物未修掉',
        inputValidator: (v) => (v && v.trim() ? true : '请填写返工原因')
      }
    )
    reason = r.value
  } catch (e) {
    return
  }
  await confirmRetouch(order.retouch.id, { pass: false, reason })
  ElMessage.success('已提交返工需求，修图师会重新处理')
  await reload()
}

function download() {
  const list = order.retouch.finalPhotos || []
  if (!list.length) {
    ElMessage.warning('暂无可下载的成片')
    return
  }
  list.forEach((url, i) => {
    const a = document.createElement('a')
    a.href = url
    a.download = `${order.orderNo}-${i + 1}.jpg`
    a.target = '_blank'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
  })
  ElMessage.success(`已开始下载 ${list.length} 张高清成片`)
}

onMounted(reload)
</script>

<style scoped>
.crumb {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--t3);
}

.crumb b {
  color: var(--t1);
  font-weight: 500;
}

.crumb .el-icon {
  font-size: 11px;
}

.head {
  display: flex;
  align-items: center;
  gap: 14px;
}

.head b.num {
  font-size: 15px;
  margin-right: 8px;
}

.head .sub {
  font-size: 12.5px;
  color: var(--t3);
  margin-top: 6px;
}

.pr {
  text-align: right;
  font-size: 22px;
  font-weight: 600;
  color: var(--warm);
}

.pr em {
  display: block;
  font-size: 11.5px;
  font-style: normal;
  color: var(--t3);
  font-weight: 400;
  margin-top: 3px;
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.rework {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #7a5216;
  background: var(--warnl);
  border: 1px solid #f0e0c4;
  border-radius: 8px;
  padding: 8px 12px;
  margin-top: 12px;
}

.rework b {
  color: var(--warn);
}
</style>
