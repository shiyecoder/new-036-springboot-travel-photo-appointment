<template>
  <div>
    <div class="page-head">
      <h1>菜单管理</h1>
      <p>菜单用于生成侧边栏导航；本页面本身不出现在任何角色的导航中</p>
      <div class="grow"></div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增菜单</el-button>
    </div>

    <div class="card">
      <el-table :data="rows" v-loading="loading" row-key="id" style="width: 100%" default-expand-all>
        <el-table-column label="菜单名称" min-width="200">
          <template #default="{ row }">
            <span class="mn" :class="{ leaf: row.path && row.path !== '#' }">
              <el-icon v-if="row.icon"><component :is="row.icon" /></el-icon>
              {{ row.name }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="路由路径" min-width="170">
          <template #default="{ row }">
            <span class="num dim">{{ row.path || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="图标组件" width="140">
          <template #default="{ row }">
            <span class="chip">{{ row.icon || '未设置' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="排序" width="80" align="center">
          <template #default="{ row }"><span class="num">{{ row.sort }}</span></template>
        </el-table-column>
        <el-table-column label="导航可见" width="100">
          <template #default="{ row }">
            <span class="pill" :class="row.visible === 1 ? 'ok' : ''">{{ row.visible === 1 ? '显示' : '隐藏' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="顶级菜单" :value="0" />
            <el-option v-for="m in parents" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" prop="name">
          <el-input v-model="form.name" maxlength="20" />
        </el-form-item>
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="如 /orders，分组可留空" />
        </el-form-item>
        <el-form-item label="图标组件">
          <el-select v-model="form.icon" filterable clearable placeholder="Element Plus 图标名" style="width: 100%">
            <el-option v-for="i in iconList" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" style="width: 100%" />
        </el-form-item>
        <el-form-item label="导航可见">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" active-text="显示" inactive-text="隐藏" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listMenu, saveMenu, updateMenu, removeMenu } from '../../api'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const raw = ref([])
const dlg = ref(false)
const formRef = ref(null)

const iconList = [
  'Odometer', 'Tickets', 'Camera', 'Calendar', 'Document', 'PictureFilled',
  'MagicStick', 'Files', 'RefreshLeft', 'Wallet', 'PieChart', 'Bell', 'User', 'Setting', 'Menu'
]

const form = reactive({ id: null, parentId: 0, name: '', path: '', icon: '', sort: 10, visible: 1 })

const rules = {
  name: [{ required: true, message: '请填写菜单名称', trigger: 'blur' }]
}

const parents = computed(() => raw.value.filter((m) => !m.parentId || m.parentId === 0))

/** 把扁平菜单拼成两级树 */
function buildTree(list) {
  const roots = list.filter((m) => !m.parentId || m.parentId === 0)
  return roots.map((r) => ({
    ...r,
    children: list.filter((c) => c.parentId === r.id)
  }))
}

async function load() {
  loading.value = true
  try {
    const res = await listMenu()
    raw.value = res.data || []
    rows.value = buildTree(raw.value)
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, parentId: 0, name: '', path: '', icon: '', sort: 10, visible: 1 })
  dlg.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    parentId: row.parentId || 0,
    name: row.name,
    path: row.path,
    icon: row.icon,
    sort: row.sort,
    visible: row.visible
  })
  dlg.value = true
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    if (form.id) {
      await updateMenu(form.id, { ...form })
      ElMessage.success('菜单已更新')
    } else {
      await saveMenu({ ...form })
      ElMessage.success('菜单已创建')
    }
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除菜单「${row.name}」？`, '删除确认', { type: 'warning' })
  } catch (e) {
    return
  }
  await removeMenu(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.mn {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
}

.mn .el-icon {
  color: var(--t3);
  font-size: 14px;
}

.mn.leaf {
  font-weight: 500;
}

.dim {
  color: var(--t3);
}

.chip {
  font-size: 11px;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--pl);
  color: var(--p);
}
</style>
