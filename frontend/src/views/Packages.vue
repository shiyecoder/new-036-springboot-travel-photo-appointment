<template>
  <div>
    <div class="page-head">
      <h1>套餐管理</h1>
      <p>维护旅拍套餐的价格、天数、精修张数与封面图</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增套餐</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="套餐名称" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-select v-model="q.city" placeholder="全部城市" clearable @change="reload">
          <el-option v-for="c in options.cities" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="q.style" placeholder="全部风格" clearable @change="reload">
          <el-option v-for="s in options.styles" :key="s" :label="s" :value="s" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option label="在售" :value="1" />
          <el-option label="已下架" :value="0" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="套餐" min-width="230">
          <template #default="{ row }">
            <div class="cell-t">
              <img :src="row.coverImage" :alt="row.name" />
              <div>
                <b>{{ row.name }}</b>
                <i>{{ row.style }} · {{ row.days }} 天</i>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="city" label="城市" width="90" />
        <el-table-column label="价格" width="110" align="right">
          <template #default="{ row }">
            <span class="num" style="color: var(--warm); font-weight: 600">{{ money(row.price) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="精修张数" width="96" align="center">
          <template #default="{ row }"><span class="num">{{ row.refinedCount }}</span> 张</template>
        </el-table-column>
        <el-table-column prop="intro" label="套餐说明" min-width="260" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'ok' : ''">{{ row.status === 1 ? '在售' : '已下架' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="140">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="toggle(row)">
              {{ row.status === 1 ? '下架' : '上架' }}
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

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dlg" :title="form.id ? '编辑套餐' : '新增套餐'" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="套餐名称" prop="name">
          <el-input v-model="form.name" placeholder="如：三亚海岛婚纱 3 天 2 晚" maxlength="40" show-word-limit />
        </el-form-item>
        <div class="grid g2">
          <el-form-item label="城市" prop="city">
            <el-input v-model="form.city" placeholder="如：三亚" />
          </el-form-item>
          <el-form-item label="摄影风格" prop="style">
            <el-select v-model="form.style" placeholder="选择风格" style="width: 100%">
              <el-option v-for="s in styleList" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="拍摄天数" prop="days">
            <el-input-number v-model="form.days" :min="1" :max="10" style="width: 100%" />
          </el-form-item>
          <el-form-item label="精修张数" prop="refinedCount">
            <el-input-number v-model="form.refinedCount" :min="1" :max="200" style="width: 100%" />
          </el-form-item>
          <el-form-item label="套餐价格" prop="price">
            <el-input-number v-model="form.price" :min="0" :step="100" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item label="上架状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="在售" inactive-text="下架" />
          </el-form-item>
        </div>
        <el-form-item label="封面图">
          <div class="up">
            <img v-if="form.coverImage" :src="form.coverImage" alt="封面" />
            <div v-else class="ph"><el-icon><Picture /></el-icon><span>未上传</span></div>
            <el-upload :show-file-list="false" :http-request="onUpload" accept="image/*">
              <el-button size="small" :loading="uploading">{{ form.coverImage ? '更换封面' : '上传封面' }}</el-button>
            </el-upload>
            <span class="tip">建议 1024×768，JPG/WEBP，小于 400KB</span>
          </div>
        </el-form-item>
        <el-form-item label="套餐说明">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="包含的服务、服装、用车等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search, Picture } from '@element-plus/icons-vue'
import { pagePackage, savePackage, updatePackage, togglePackage, publicPackageOptions, uploadFile } from '../api'
import { money, formatTime } from '../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const dlg = ref(false)
const formRef = ref(null)
const options = reactive({ cities: [], styles: [] })
const styleList = ['海岛', '古城', '山野', '街拍', '纪实', '夜景']

const q = reactive({ page: 1, size: 8, keyword: '', city: '', style: '', status: null })

const form = reactive({
  id: null,
  name: '',
  city: '',
  style: '',
  days: 3,
  refinedCount: 30,
  price: 0,
  coverImage: '',
  intro: '',
  status: 1
})

const rules = {
  name: [{ required: true, message: '请填写套餐名称', trigger: 'blur' }],
  city: [{ required: true, message: '请填写城市', trigger: 'blur' }],
  style: [{ required: true, message: '请选择风格', trigger: 'change' }],
  price: [{ required: true, message: '请填写价格', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const res = await pagePackage({
      page: q.page,
      size: q.size,
      keyword: q.keyword || undefined,
      city: q.city || undefined,
      style: q.style || undefined,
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
  q.city = ''
  q.style = ''
  q.status = null
  reload()
}

function openCreate() {
  Object.assign(form, {
    id: null,
    name: '',
    city: '',
    style: '',
    days: 3,
    refinedCount: 30,
    price: 0,
    coverImage: '',
    intro: '',
    status: 1
  })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    name: row.name,
    city: row.city,
    style: row.style,
    days: row.days,
    refinedCount: row.refinedCount,
    price: Number(row.price),
    coverImage: row.coverImage,
    intro: row.intro,
    status: row.status
  })
  dlg.value = true
}

async function onUpload({ file }) {
  uploading.value = true
  try {
    const res = await uploadFile(file, 'package')
    form.coverImage = res.data.url
    ElMessage.success('封面已上传')
  } finally {
    uploading.value = false
  }
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    const payload = { ...form }
    if (form.id) {
      await updatePackage(form.id, payload)
      ElMessage.success('套餐已更新')
    } else {
      await savePackage(payload)
      ElMessage.success('套餐已创建')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await togglePackage(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success(row.status === 1 ? '已下架' : '已上架')
  load()
}

onMounted(async () => {
  load()
  try {
    const res = await publicPackageOptions()
    options.cities = res.data.cities || []
    options.styles = res.data.styles || []
  } catch (e) {
    /* 选项失败不阻塞列表 */
  }
})
</script>

<style scoped>
.up {
  display: flex;
  align-items: center;
  gap: 10px;
}

.up img,
.up .ph {
  width: 78px;
  height: 58px;
  border-radius: 7px;
  object-fit: cover;
  background: var(--pl);
  border: 1px solid var(--line);
}

.up .ph {
  display: grid;
  place-items: center;
  color: var(--t3);
  font-size: 10px;
  gap: 2px;
}

.up .tip {
  font-size: 11px;
  color: var(--t3);
}
</style>
