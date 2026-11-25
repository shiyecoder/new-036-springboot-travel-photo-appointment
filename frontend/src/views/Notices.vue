<template>
  <div>
    <div class="page-head">
      <h1>公告管理</h1>
      <p>发布后同步出现在门户首页与后台铃铛提醒</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">发布公告</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="公告标题" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="标题" min-width="240">
          <template #default="{ row }">
            <div class="nt">
              <b>{{ row.title }}</b>
              <i>{{ row.content }}</i>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="面向角色" width="110">
          <template #default="{ row }">
            <span class="pill info">{{ roleText(row.targetRole) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="noticeType(row.publishStatus)">{{ noticeText(row.publishStatus) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="140">
          <template #default="{ row }">{{ row.publishAt ? fmt(row.publishAt) : '—' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="140">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.publishStatus === 1 ? 'warning' : 'success'" size="small" @click="toggle(row)">
              {{ row.publishStatus === 1 ? '下线' : '发布' }}
            </el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '发布公告'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="如：国庆档期加推公告" />
        </el-form-item>
        <el-form-item label="面向角色">
          <el-select v-model="form.targetRole" style="width: 100%">
            <el-option label="全部角色" value="all" />
            <el-option label="客户" value="customer" />
            <el-option label="摄影师" value="photographer" />
            <el-option label="修图师" value="retoucher" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :value="0">存为草稿</el-radio>
            <el-radio :value="1">立即发布</el-radio>
          </el-radio-group>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { pageNoticeAdmin, saveNotice, updateNotice, toggleNotice, removeNotice } from '../api'
import { noticeText, noticeType, roleText } from '../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dlg = ref(false)
const formRef = ref(null)

const q = reactive({ page: 1, size: 8, keyword: '', status: null })
const form = reactive({ id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })

const rules = {
  title: [{ required: true, message: '请填写公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请填写公告内容', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const res = await pageNoticeAdmin({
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

function openCreate() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: 'all', publishStatus: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    title: row.title,
    content: row.content,
    targetRole: row.targetRole || 'all',
    publishStatus: row.publishStatus
  })
  dlg.value = true
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (form.id) {
      await updateNotice(form.id, { ...form })
      ElMessage.success('公告已更新')
    } else {
      await saveNotice({ ...form })
      ElMessage.success('公告已保存')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await toggleNotice(row.id, row.publishStatus === 1 ? 2 : 1)
  ElMessage.success(row.publishStatus === 1 ? '已下线' : '已发布')
  load()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
  } catch (e) {
    return
  }
  await removeNotice(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.nt b {
  display: block;
  font-size: 13px;
  font-weight: 500;
}

.nt i {
  display: block;
  font-style: normal;
  font-size: 11.5px;
  color: var(--t3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 2px;
}
</style>
