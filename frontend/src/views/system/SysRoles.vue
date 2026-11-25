<template>
  <div>
    <div class="page-head">
      <h1>角色管理</h1>
      <p>角色决定数据范围与可见菜单；「菜单管理」自身不出现在任何角色的导航里</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增角色</el-button>
    </div>

    <div class="grid g4">
      <div v-for="r in rows" :key="r.id" class="card role">
        <div class="rh">
          <span class="pill" :class="rolePill(r.code)">{{ r.code }}</span>
          <div class="grow"></div>
          <el-button link type="primary" size="small" @click="openEdit(r)">编辑</el-button>
        </div>
        <b class="rn">{{ r.name }}</b>
        <p class="rr">{{ r.remark || '—' }}</p>
        <div class="divider"></div>
        <div class="rm">
          <span><i>{{ r.userCount }}</i> 个账号</span>
          <span><i>{{ (r.menuIds || []).length }}</i> 个菜单</span>
        </div>
        <div class="perm">
          <span v-for="p in perms(r)" :key="p" class="chip">{{ p }}</span>
        </div>
        <div class="rf">
          <el-button size="small" @click="openAssign(r)">分配菜单</el-button>
          <el-button size="small" text type="danger" :disabled="r.code === 'manager'" @click="remove(r)">删除</el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑角色' : '新增角色'" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="form.name" maxlength="20" placeholder="如：门店顾问" />
        </el-form-item>
        <el-form-item label="角色编码" prop="code">
          <el-input v-model="form.code" :disabled="!!form.id" maxlength="20" placeholder="英文小写，如 advisor" />
        </el-form-item>
        <el-form-item label="权限点">
          <el-input v-model="form.permissions" type="textarea" :rows="3" placeholder='JSON 数组，如 ["order:view","order:create"]' />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="80" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="asDlg" :title="'为「' + (cur.name || '') + '」分配菜单'" width="520px">
      <el-tree
        ref="treeRef"
        :data="tree"
        show-checkbox
        node-key="id"
        :default-checked-keys="cur.menuIds || []"
        :props="{ label: 'name', children: 'children' }"
        default-expand-all
      />
      <template #footer>
        <el-button @click="asDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAssign">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listRole, saveRole, updateRole, removeRole, assignMenus, menuTree } from '../../api'

const saving = ref(false)
const rows = ref([])
const tree = ref([])
const dlg = ref(false)
const asDlg = ref(false)
const formRef = ref(null)
const treeRef = ref(null)
const cur = reactive({ id: null, name: '', menuIds: [] })

const form = reactive({ id: null, name: '', code: '', permissions: '', remark: '' })

const rules = {
  name: [{ required: true, message: '请填写角色名称', trigger: 'blur' }],
  code: [
    { required: true, message: '请填写角色编码', trigger: 'blur' },
    { pattern: /^[a-z][a-z0-9_]{1,19}$/, message: '小写字母开头，可含数字下划线', trigger: 'blur' }
  ]
}

function rolePill(code) {
  return { manager: 'info', photographer: 'ice', retoucher: 'warn', customer: '' }[code] || ''
}

function perms(r) {
  if (!r.permissions) return []
  try {
    const arr = JSON.parse(r.permissions)
    return Array.isArray(arr) ? arr.slice(0, 4) : []
  } catch (e) {
    return String(r.permissions).replaceAll('[', '').replaceAll(']', '').replaceAll('"', '').split(',').slice(0, 4)
  }
}

async function load() {
  const res = await listRole()
  rows.value = res.data || []
}

function openCreate() {
  Object.assign(form, { id: null, name: '', code: '', permissions: '', remark: '' })
  dlg.value = true
}

function openEdit(r) {
  Object.assign(form, {
    id: r.id,
    name: r.name,
    code: r.code,
    permissions: r.permissions,
    remark: r.remark
  })
  dlg.value = true
}

function openAssign(r) {
  cur.id = r.id
  cur.name = r.name
  cur.menuIds = r.menuIds || []
  asDlg.value = true
  setTimeout(() => {
    if (treeRef.value) treeRef.value.setCheckedKeys(cur.menuIds)
  }, 60)
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (form.id) {
      await updateRole(form.id, { ...form })
      ElMessage.success('角色已更新')
    } else {
      await saveRole({ ...form })
      ElMessage.success('角色已创建')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function doAssign() {
  const ids = treeRef.value.getCheckedKeys().concat(treeRef.value.getHalfCheckedKeys())
  saving.value = true
  try {
    await assignMenus(cur.id, ids)
    ElMessage.success('菜单权限已保存')
    asDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(r) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${r.name}」？该角色下仍有 ${r.userCount} 个账号。`, '删除确认', {
      type: 'warning'
    })
  } catch (e) {
    return
  }
  await removeRole(r.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  load()
  const res = await menuTree()
  tree.value = res.data || []
})
</script>

<style scoped>
.role {
  display: flex;
  flex-direction: column;
}

.rh {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rn {
  font-size: 15px;
  font-weight: 600;
  margin-top: 10px;
}

.rr {
  font-size: 12px;
  color: var(--t3);
  margin: 5px 0 0;
  line-height: 1.7;
  min-height: 34px;
}

.rm {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--t2);
}

.rm i {
  font-style: normal;
  font-weight: 600;
  color: var(--t1);
  font-variant-numeric: tabular-nums;
}

.perm {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: 10px;
  min-height: 24px;
}

.rf {
  margin-top: auto;
  padding-top: 12px;
  display: flex;
  justify-content: space-between;
}
</style>
