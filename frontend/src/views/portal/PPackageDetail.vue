<template>
  <div class="portal-wrap">
    <div class="crumb">
      <router-link to="/p/home">首页</router-link>
      <el-icon><ArrowRight /></el-icon>
      <router-link to="/p/packages">全部套餐</router-link>
      <el-icon><ArrowRight /></el-icon>
      <b>{{ pkg.name || '套餐详情' }}</b>
    </div>

    <div class="grid g23 mt14">
      <!-- 左：套餐信息 -->
      <div>
        <div class="card flat">
          <div class="cover">
            <img :src="pkg.coverImage" :alt="pkg.name" />
            <span class="city">{{ pkg.city }}</span>
          </div>
          <div class="info">
            <h2>{{ pkg.name }}</h2>
            <div class="meta">
              <span class="chip">{{ pkg.style }}</span>
              <span>{{ pkg.days }} 天拍摄</span>
              <span>精修 {{ pkg.refinedCount }} 张</span>
              <span>底片全送</span>
            </div>
            <p class="intro">{{ pkg.intro || '套餐详情以门店最终确认为准。' }}</p>
            <div class="price-row">
              <div class="price">{{ money(pkg.price) }}<em>起 / 套</em></div>
              <div class="dep">定金 {{ money(deposit) }}（30%），支付后锁定档期</div>
            </div>
          </div>
        </div>

        <div class="card mt14">
          <div class="card-h"><b>服务说明</b><span>下单前请确认</span></div>
          <div class="steps">
            <div class="st">
              <b>01 选套餐与档期</b>
              <p>选择套餐后挑摄影师，再挑该摄影师的可约日期，支付定金即锁定档期。</p>
            </div>
            <div class="st">
              <b>02 拍摄与传原片</b>
              <p>拍摄完成后摄影师上传原片，订单进入「已拍摄」，你可以在线挑精修片。</p>
            </div>
            <div class="st">
              <b>03 选片与加选</b>
              <p>选中张数超过套餐精修张数 50% 需店长确认，加选按 80 元/张计费。</p>
            </div>
            <div class="st">
              <b>04 修片与交付</b>
              <p>修片完成后先看带水印预览，确认后开放高清成片下载；不满意可返工。</p>
            </div>
          </div>
        </div>
      </div>

      <!-- 右：下单卡 -->
      <div>
        <div class="card sticky">
          <div class="card-h"><b>预约下单</b><span>三步完成</span></div>

          <div class="field">
            <label>1. 选择摄影师</label>
            <el-select v-model="form.photographerId" placeholder="选择摄影师" filterable style="width: 100%" @change="onPhotographer">
              <el-option
                v-for="pg in photographers"
                :key="pg.id"
                :label="pg.name + ' · ' + pg.city + ' · ' + pg.style"
                :value="pg.id"
              />
            </el-select>
            <div v-if="curPg" class="pg">
              <el-avatar :size="34" :src="curPg.avatar || ''">{{ curPg.name.slice(0, 1) }}</el-avatar>
              <div>
                <b>{{ curPg.name }} <i>{{ Number(curPg.rating).toFixed(1) }} 分</i></b>
                <span>{{ curPg.intro || '擅长' + curPg.style + '风格' }}</span>
              </div>
            </div>
          </div>

          <div class="field">
            <label>2. 选择拍摄日期</label>
            <el-date-picker v-model="month" type="month" value-format="YYYY-MM" placeholder="选择月份" style="width: 100%" @change="loadSlots" />
            <div v-if="freeDates.length" class="dates">
              <button
                v-for="d in freeDates"
                :key="d"
                type="button"
                class="dt"
                :class="{ on: form.shootDate === d }"
                @click="form.shootDate = d"
              >
                <b>{{ d.slice(8) }}</b>
                <span>{{ d.slice(5, 7) }} 月</span>
              </button>
            </div>
            <div v-else-if="form.photographerId" class="empty small">该月暂无可约档期，换个摄影师或月份</div>
            <div v-else class="empty small">请先选择摄影师</div>
          </div>

          <div class="field">
            <label>3. 联系方式</label>
            <el-input v-model="form.contactName" placeholder="联系人姓名" maxlength="20" style="margin-bottom: 8px" />
            <el-input v-model="form.contactPhone" placeholder="手机号，便于门店联系" maxlength="11" />
          </div>

          <div class="field">
            <label>备注（选填）</label>
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="100" placeholder="如：希望多拍夜景、需要化妆师等" />
          </div>

          <div class="sum">
            <div class="kv"><span class="k">套餐金额</span><span class="v num amount">{{ money(pkg.price) }}</span></div>
            <div class="kv"><span class="k">需付定金</span><span class="v num amount">{{ money(deposit) }}</span></div>
            <div class="kv"><span class="k">拍摄日期</span><span class="v num">{{ form.shootDate || '—' }}</span></div>
          </div>

          <el-button type="primary" class="submit" :loading="submitting" :disabled="!canSubmit" @click="submit">
            支付定金并锁定档期
          </el-button>
          <p class="tip">演示环境不会真实扣款，定金记为已支付；取消订单可释放档期。</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight } from '@element-plus/icons-vue'
import { publicPackages, publicPhotographers, publicFreeSlots, createOrder } from '../../api'
import { money, currentMonth } from '../../utils/format'

const route = useRoute()
const router = useRouter()

const pkg = ref({})
const photographers = ref([])
const freeDates = ref([])
const month = ref(currentMonth())
const submitting = ref(false)

const form = reactive({
  photographerId: null,
  shootDate: '',
  contactName: '',
  contactPhone: '',
  remark: ''
})

const deposit = computed(() => (Number(pkg.value.price || 0) * 0.3).toFixed(2))
const curPg = computed(() => photographers.value.find((p) => p.id === form.photographerId) || null)
const canSubmit = computed(() => !!(form.photographerId && form.shootDate && form.contactName && form.contactPhone))

async function loadSlots() {
  form.shootDate = ''
  freeDates.value = []
  if (!form.photographerId) return
  const res = await publicFreeSlots({ photographerId: form.photographerId, month: month.value })
  freeDates.value = res.data || []
}

function onPhotographer() {
  loadSlots()
}

async function submit() {
  if (!canSubmit.value) {
    ElMessage.warning('请选择摄影师、拍摄日期并填写联系方式')
    return
  }
  try {
    await ElMessageBox.confirm(
      `将预定 ${curPg.value.name} 的 ${form.shootDate} 档期，支付定金 ${money(deposit.value)}。确定吗？`,
      '确认下单',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const res = await createOrder({
      packageId: pkg.value.id,
      photographerId: form.photographerId,
      shootDate: form.shootDate,
      contactName: form.contactName,
      contactPhone: form.contactPhone,
      remark: form.remark
    })
    ElMessage.success('下单成功，档期已锁定：' + res.data.orderNo)
    router.push('/p/orders')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const id = Number(route.params.id)
  const all = await publicPackages()
  pkg.value = (all.data || []).find((p) => p.id === id) || {}
  const pgs = await publicPhotographers({})
  const pool = pgs.data || []
  // 同城摄影师优先，不够时补齐其他城市（档期仍按摄影师维度校验）
  const local = pool.filter((x) => x.city === pkg.value.city)
  photographers.value = local.length ? local.concat(pool.filter((x) => x.city !== pkg.value.city)) : pool
  if (photographers.value.length === 1) {
    form.photographerId = photographers.value[0].id
    loadSlots()
  }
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

.card.flat {
  padding: 0;
  overflow: hidden;
}

.cover {
  position: relative;
  height: 300px;
  background: var(--pl);
}

.cover img {
  width: 100%;
  height: 300px;
  object-fit: cover;
  display: block;
}

.cover .city {
  position: absolute;
  left: 14px;
  top: 14px;
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--p);
}

.info {
  padding: 18px 20px 20px;
}

.info h2 {
  font-size: 21px;
  font-weight: 600;
  margin: 0;
  color: var(--pd);
}

.meta {
  display: flex;
  gap: 14px;
  align-items: center;
  font-size: 12.5px;
  color: var(--t2);
  margin-top: 10px;
  flex-wrap: wrap;
}

.intro {
  font-size: 13px;
  color: var(--t2);
  line-height: 1.95;
  margin: 14px 0 0;
}

.price-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line2);
}

.price {
  font-size: 26px;
  font-weight: 600;
  color: var(--warm);
}

.price em {
  font-size: 12px;
  font-style: normal;
  color: var(--t3);
  font-weight: 400;
  margin-left: 4px;
}

.dep {
  font-size: 12px;
  color: var(--t3);
}

.steps {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.st {
  background: #fdfcfa;
  border: 1px solid var(--line2);
  border-radius: 9px;
  padding: 12px 14px;
}

.st b {
  font-size: 13px;
  font-weight: 600;
}

.st p {
  font-size: 12px;
  color: var(--t2);
  line-height: 1.8;
  margin: 6px 0 0;
}

.card.sticky {
  position: sticky;
  top: 78px;
}

.field {
  margin-bottom: 16px;
}

.field label {
  display: block;
  font-size: 12.5px;
  color: var(--t2);
  margin-bottom: 7px;
}

.pg {
  display: flex;
  gap: 9px;
  align-items: center;
  margin-top: 9px;
  background: #fdfcfa;
  border: 1px solid var(--line2);
  border-radius: 8px;
  padding: 8px 10px;
}

.pg b {
  display: block;
  font-size: 12.5px;
}

.pg b i {
  font-style: normal;
  font-size: 11px;
  color: var(--warm);
  margin-left: 4px;
}

.pg span {
  font-size: 11.5px;
  color: var(--t3);
}

.dates {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 6px;
  margin-top: 9px;
}

.dt {
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 7px;
  padding: 6px 0;
  cursor: pointer;
  transition: all 0.15s ease;
}

.dt b {
  display: block;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}

.dt span {
  font-size: 10px;
  color: var(--t3);
}

.dt:hover {
  border-color: var(--p);
}

.dt.on {
  background: var(--p);
  border-color: var(--p);
}

.dt.on b,
.dt.on span {
  color: #fff;
}

.empty.small {
  padding: 14px 0;
  font-size: 12px;
}

.sum {
  border-top: 1px dashed var(--line);
  padding-top: 10px;
  margin-top: 4px;
}

.amount {
  color: var(--warm);
  font-weight: 600;
}

.submit {
  width: 100%;
  height: 42px;
  margin-top: 12px;
  font-size: 14px;
}

.tip {
  font-size: 11px;
  color: var(--t3);
  line-height: 1.7;
  margin: 9px 0 0;
  text-align: center;
}
</style>
