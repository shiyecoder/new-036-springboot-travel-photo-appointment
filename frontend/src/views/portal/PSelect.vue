<template>
  <div class="portal-wrap">
    <div class="crumb">
      <router-link to="/p/orders">我的订单</router-link>
      <el-icon><ArrowRight /></el-icon>
      <b>在线选片</b>
    </div>

    <div class="card mt14 bar-card">
      <div class="bi">
        <b>{{ order.packageName || '—' }}</b>
        <span>订单 <i class="num">{{ order.orderNo }}</i> · 拍摄日 {{ order.shootDate }} · 摄影师 {{ order.photographerName }}</span>
      </div>
      <div class="grow"></div>
      <div class="nums">
        <div><b>{{ order.refinedCount || 0 }}</b><span>套餐精修</span></div>
        <div><b class="on">{{ picked.length }}</b><span>已选</span></div>
        <div><b :class="{ warn: extraCount > 0 }">{{ extraCount }}</b><span>加选</span></div>
        <div><b class="fee">{{ money(extraFee) }}</b><span>加选费用</span></div>
      </div>
      <el-button type="primary" :disabled="!picked.length || !editable" :loading="submitting" @click="submit">
        {{ existing && existing.approveStatus === 1 ? '重新提交选片' : '提交选片' }}
      </el-button>
    </div>

    <div v-if="existing" class="card mt14 notice">
      <el-icon><InfoFilled /></el-icon>
      <div>
        已提交过选片：选中 <b>{{ existing.selectedCount }}</b> 张，加选 <b>{{ existing.extraCount }}</b> 张，
        {{ approveText(existing.approveStatus) }}。
        <span v-if="existing.rejectReason" style="color: var(--bad)">驳回原因：{{ existing.rejectReason }}</span>
        <span v-if="!editable">订单已进入修片环节，不能再修改选片。</span>
      </div>
    </div>

    <div class="card mt14">
      <div class="card-h">
        <b>原片（共 {{ shots.length }} 张）</b>
        <span>点击图片选中 / 取消，选中张数可超过套餐精修张数</span>
        <div class="grow"></div>
        <el-button size="small" text @click="clearAll" :disabled="!picked.length">清空选择</el-button>
      </div>
      <div v-if="shots.length" class="shot-grid">
        <div v-for="(s, i) in shots" :key="s.id" class="shot" :class="{ on: picked.includes(s.id) }" @click="toggle(s)">
          <img :src="s.filePath" :alt="'原片' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
          <span v-if="picked.includes(s.id)" class="tick">{{ picked.indexOf(s.id) + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">摄影师还没上传原片，请稍后再来</div>
    </div>

    <div class="card mt14 tipcard">
      <div class="card-h"><b>选片规则</b></div>
      <div class="kv"><span class="k">套餐内</span><span class="v">套餐精修张数以内不额外收费</span></div>
      <div class="kv"><span class="k">加选</span><span class="v">超出部分按 80 元/张计费</span></div>
      <div class="kv"><span class="k">需审核</span><span class="v">加选超过套餐张数的 50%，需店长确认后进入修片</span></div>
      <div class="kv"><span class="k">水印</span><span class="v">修片完成后先给带水印预览，确认后才提供高清成片</span></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight, InfoFilled } from '@element-plus/icons-vue'
import { getOrder, orderOriginals, selectionByOrder, submitSelection } from '../../api'
import { money, approveText } from '../../utils/format'

const route = useRoute()
const router = useRouter()

const order = reactive({})
const existing = ref(null)
const shots = ref([])
const picked = ref([])
const submitting = ref(false)

const EXTRA_PRICE = 80

const extraCount = computed(() => Math.max(0, picked.value.length - Number(order.refinedCount || 0)))
const extraFee = computed(() => (extraCount.value * EXTRA_PRICE).toFixed(2))
const editable = computed(() => order.status === 1 || order.status === 2)

function toggle(s) {
  if (!editable.value) {
    ElMessage.warning('订单已进入修片环节，不能再修改选片')
    return
  }
  const i = picked.value.indexOf(s.id)
  if (i >= 0) picked.value.splice(i, 1)
  else picked.value.push(s.id)
}

function clearAll() {
  picked.value = []
}

async function submit() {
  const extra = extraCount.value
  const tip = extra > 0
    ? `本次选中 ${picked.value.length} 张，其中加选 ${extra} 张，加选费用 ${money(extraFee.value)}。加选超过套餐张数一半时需店长确认。`
    : `本次选中 ${picked.value.length} 张，未超出套餐精修张数，无需额外费用。`
  try {
    await ElMessageBox.confirm(tip, '提交选片', { type: 'warning' })
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const res = await submitSelection({ orderId: order.id, selectedIds: picked.value })
    const d = res.data || {}
    ElMessage.success(d.needApprove ? '已提交，加选较多，等待店长确认' : '选片已提交，进入修片环节')
    router.push('/p/progress/' + order.id)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const id = Number(route.params.orderId)
  const [o, s, sel] = await Promise.all([getOrder(id), orderOriginals(id), selectionByOrder(id)])
  Object.assign(order, o.data || {})
  shots.value = s.data || []
  existing.value = (sel.data || {}).selection || null
  // 后端 selected 字段是逗号分隔的原片 id 字符串
  const raw = existing.value ? existing.value.selected : ''
  picked.value = raw ? String(raw).split(',').filter(Boolean).map(Number) : []
})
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

.bar-card {
  display: flex;
  align-items: center;
  gap: 20px;
}

.bi b {
  font-size: 14.5px;
  display: block;
}

.bi span {
  font-size: 12px;
  color: var(--t3);
}

.bi i {
  font-style: normal;
}

.nums {
  display: flex;
  gap: 22px;
}

.nums div {
  text-align: center;
}

.nums b {
  display: block;
  font-size: 18px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.nums b.on {
  color: var(--p);
}

.nums b.warn {
  color: var(--warm);
}

.nums b.fee {
  color: var(--warm);
}

.nums span {
  font-size: 11px;
  color: var(--t3);
}

.notice {
  display: flex;
  gap: 9px;
  align-items: flex-start;
  background: var(--warnl);
  border-color: #f0e0c4;
  font-size: 12.5px;
  color: #7a5216;
  line-height: 1.75;
}

.notice .el-icon {
  color: var(--warn);
  margin-top: 2px;
}

.tipcard .kv .k {
  width: 66px;
}
</style>
