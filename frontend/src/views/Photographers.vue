<template>
  <div>
    <div class="page-head">
      <h1>摄影师管理</h1>
      <p>签约摄影师档案：所在城市、擅长风格、作品集与在职状态</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增摄影师</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="姓名" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-select v-model="q.city" placeholder="全部城市" clearable @change="reload">
          <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option label="在职可约" :value="1" />
          <el-option label="休假中" :value="0" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="摄影师" min-width="190">
          <template #default="{ row }">
            <div class="cell-t">
              <img :src="row.avatar" :alt="row.name" style="width: 34px; height: 34px; border-radius: 50%" />
              <div>
                <b>{{ row.name }}</b>
                <i>{{ row.city || '—' }}</i>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="style" label="擅长风格" width="130" />
        <el-table-column label="评分" width="130">
          <template #default="{ row }">
            <el-icon v-for="i in 5" :key="i" class="star" :class="{ on: i <= Math.round(Number(row.rating)) }">
              <StarFilled />
            </el-icon>
            <span class="num rate">{{ Number(row.rating).toFixed(1) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="works" label="代表作品 / 简介" min-width="280" show-overflow-tooltip />
        <el-table-column label="作品数" width="84" align="center">
          <template #default="{ row }"><span class="num">{{ (row.workList || []).length }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'ok' : 'warn'">{{ row.status === 1 ? '在职可约' : '休假中' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" size="small" @click="viewWorks(row)">作品</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑摄影师' : '新增摄影师'" width="600px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <div class="grid g2">
          <el-form-item label="姓名" prop="name">
            <el-input v-model="form.name" placeholder="真实姓名" maxlength="20" />
          </el-form-item>
          <el-form-item label="所在城市" prop="city">
            <el-select v-model="form.city" placeholder="选择城市" filterable allow-create style="width: 100%">
              <el-option v-for="c in cityList" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="擅长风格" prop="style">
            <el-select v-model="form.style" placeholder="选择风格" style="width: 100%">
              <el-option v-for="s in styleList" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="评分">
            <el-input-number v-model="form.rating" :min="1" :max="5" :step="0.1" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="在职状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="在职" inactive-text="休假" />
          </el-form-item>
          <el-form-item label="关联账号">
            <el-select v-model="form.userId" placeholder="绑定摄影师账号" clearable style="width: 100%">
              <el-option v-for="u in pgUsers" :key="u.id" :label="u.realName + '（' + u.username + '）'" :value="u.id" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="代表作品">
          <el-input v-model="form.works" placeholder="如：三亚海岛 / 大理古城 / 青海湖" maxlength="60" />
        </el-form-item>
        <el-form-item label="头像">
          <div class="up">
            <el-avatar :size="52" :src="form.avatar || ''">{{ (form.name || 'P').slice(0, 1) }}</el-avatar>
            <el-upload :show-file-list="false" :http-request="onUpload" accept="image/*">
              <el-button size="small" :loading="uploading">上传头像</el-button>
            </el-upload>
            <span class="tip">建议 1024×1024 正方形</span>
          </div>
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="workDlg" :title="(cur.name || '') + ' · 作品集'" width="680px">
      <div v-if="(cur.workList || []).length" class="shots">
        <div v-for="(w, i) in cur.workList" :key="i" class="s">
          <img :src="w" :alt="'作品' + (i + 1)" />
          <span class="idx">0{{ i + 1 }}</span>
        </div>
      </div>
      <div v-else class="empty">该摄影师暂未上传作品图</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Search, StarFilled } from '@element-plus/icons-vue'
import { pagePhotographer, savePhotographer, updatePhotographer, pageUser, uploadFile } from '../api'

const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const rows = ref([])
const total = ref(0)
const dlg = ref(false)
const workDlg = ref(false)
const formRef = ref(null)
const pgUsers = ref([])
const cities = ref([])
const cur = reactive({ name: '', workList: [] })

const cityList = ['三亚', '大理', '厦门', '青岛', '杭州', '成都', '丽江', '北海']
const styleList = ['海岛', '古城', '山野', '街拍', '纪实', '夜景']

const q = reactive({ page: 1, size: 8, keyword: '', city: '', status: null })

const form = reactive({
  id: null,
  userId: null,
  name: '',
  city: '',
  style: '',
  works: '',
  avatar: '',
  intro: '',
  rating: 5,
  status: 1
})

const rules = {
  name: [{ required: true, message: '请填写姓名', trigger: 'blur' }],
  city: [{ required: true, message: '请选择城市', trigger: 'change' }],
  style: [{ required: true, message: '请选择擅长风格', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const res = await pagePhotographer({
      page: q.page,
      size: q.size,
      keyword: q.keyword || undefined,
      city: q.city || undefined,
      status: q.status === null || q.status === '' ? undefined : q.status
    })
    rows.value = res.data.records || []
    total.value = res.data.total || 0
    const set = new Set(cities.value)
    rows.value.forEach((r) => r.city && set.add(r.city))
    cities.value = Array.from(set)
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
  q.status = null
  reload()
}

function openCreate() {
  Object.assign(form, {
    id: null,
    userId: null,
    name: '',
    city: '',
    style: '',
    works: '',
    avatar: '',
    intro: '',
    rating: 5,
    status: 1
  })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    userId: row.userId,
    name: row.name,
    city: row.city,
    style: row.style,
    works: row.works,
    avatar: row.avatar,
    intro: row.intro,
    rating: Number(row.rating),
    status: row.status
  })
  dlg.value = true
}

function viewWorks(row) {
  cur.name = row.name
  cur.workList = row.workList || []
  workDlg.value = true
}

async function onUpload({ file }) {
  uploading.value = true
  try {
    const res = await uploadFile(file, 'avatar')
    form.avatar = res.data.url
    ElMessage.success('头像已上传')
  } finally {
    uploading.value = false
  }
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (form.id) {
      await updatePhotographer(form.id, { ...form })
      ElMessage.success('摄影师资料已更新')
    } else {
      await savePhotographer({ ...form })
      ElMessage.success('摄影师已新增')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  load()
  try {
    const res = await pageUser({ page: 1, size: 100, roleCode: 'photographer' })
    pgUsers.value = res.data.records || []
  } catch (e) {
    /* 账号下拉失败不影响主流程 */
  }
})
</script>

<style scoped>
.star {
  font-size: 11px;
  color: #e2ddd3;
}

.star.on {
  color: var(--warm);
}

.rate {
  font-size: 11.5px;
  color: var(--t3);
  margin-left: 4px;
}

.up {
  display: flex;
  align-items: center;
  gap: 12px;
}

.up .tip {
  font-size: 11px;
  color: var(--t3);
}

.shots {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}

.shots .s {
  position: relative;
  aspect-ratio: 3/4;
  border-radius: 8px;
  overflow: hidden;
  background: var(--pl);
}

.shots .s img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.shots .s .idx {
  position: absolute;
  left: 6px;
  bottom: 6px;
  font-size: 10.5px;
  color: #fff;
  background: rgba(20, 24, 40, 0.45);
  padding: 1px 6px;
  border-radius: 999px;
}
</style>
