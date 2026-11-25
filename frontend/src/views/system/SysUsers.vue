<template>
  <div>
    <div class="page-head">
      <h1>用户管理</h1>
      <p>账号按角色划分数据范围：店长全量、摄影师看自己的单、修图师看自己的任务、客户只看门户</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="账号 / 姓名" clearable :prefix-icon="Search" @keyup.enter="reload" @clear="reload" />
        <el-select v-model="q.roleCode" placeholder="全部角色" clearable @change="reload">
          <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable @change="reload">
          <el-option label="正常" :value="1" />
          <el-option label="已禁用" :value="0" />
        </el-select>
        <el-button @click="reload">查询</el-button>
        <el-button text @click="reset">重置</el-button>
      </div>
    </div>

    <div class="card mt14">
      <el-table :data="rows" v-loading="loading" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="cell-t">
              <el-avatar :size="30" :src="row.avatar || ''">{{ (row.realName || row.username).slice(0, 1) }}</el-avatar>
              <div>
                <b>{{ row.realName || '—' }}</b>
                <i class="num">{{ row.username }}</i>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <span class="pill" :class="rolePill(row.roleCode)">{{ row.roleName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="手机号" width="130">
          <template #default="{ row }"><span class="num">{{ row.phone || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="最后登录" width="150">
          <template #default="{ row }">{{ row.lastLoginAt ? fmt(row.lastLoginAt) : '未登录' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" width="150">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <span class="pill" :class="row.status === 1 ? 'ok' : 'bad'">{{ row.status === 1 ? '正常' : '已禁用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="toggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="danger" size="small" :disabled="row.username === 'admin'" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑用户' : '新增用户'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="登录账号" prop="username">
          <el-input v-model="form.username" :disabled="!!form.id" maxlength="20" placeholder="字母或数字，登录用" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" prop="password">
          <el-input v-model="form.password" placeholder="至少 6 位" show-password />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="20" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="11" />
        </el-form-item>
        <el-form-item label="角色" prop="roleCode">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option v-for="r in roles" :key="r.code" :label="r.name + ' · ' + r.code" :value="r.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="正常" inactive-text="禁用" />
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
import { pageUser, saveUser, updateUser, toggleUser, removeUser, listRole } from '../../api'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dlg = ref(false)
const formRef = ref(null)
const roles = ref([])

const q = reactive({ page: 1, size: 8, keyword: '', roleCode: '', status: null })
const form = reactive({
  id: null,
  username: '',
  password: '',
  realName: '',
  phone: '',
  roleCode: 'customer',
  status: 1
})

const rules = {
  username: [
    { required: true, message: '请填写登录账号', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '3-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [{ min: 6, message: '初始密码至少 6 位', trigger: 'blur' }],
  realName: [{ required: true, message: '请填写真实姓名', trigger: 'blur' }],
  roleCode: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

function rolePill(code) {
  return { manager: 'info', photographer: 'ice', retoucher: 'warn', customer: '' }[code] || ''
}

async function load() {
  loading.value = true
  try {
    const res = await pageUser({
      page: q.page,
      size: q.size,
      keyword: q.keyword || undefined,
      roleCode: q.roleCode || undefined,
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
  q.roleCode = ''
  q.status = null
  reload()
}

function openCreate() {
  Object.assign(form, {
    id: null,
    username: '',
    password: '',
    realName: '',
    phone: '',
    roleCode: 'customer',
    status: 1
  })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    username: row.username,
    password: '',
    realName: row.realName,
    phone: row.phone,
    roleCode: row.roleCode,
    status: row.status
  })
  dlg.value = true
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (form.id) {
      await updateUser(form.id, { ...form })
      ElMessage.success('用户已更新')
    } else {
      await saveUser({ ...form })
      ElMessage.success('用户已创建')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await toggleUser(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success(row.status === 1 ? '已禁用' : '已启用')
  load()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.realName || row.username}」？`, '删除确认', { type: 'warning' })
  } catch (e) {
    return
  }
  await removeUser(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  const res = await listRole()
  roles.value = res.data || []
})
</script>

<style scoped>
.cell-t i {
  font-style: normal;
}

.dim {
  color: var(--t3);
}
</style>
