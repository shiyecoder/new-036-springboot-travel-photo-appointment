<template>
  <div>
    <div class="page-head">
      <h1>个人中心</h1>
      <p>修改资料、更换头像与登录密码</p>
    </div>

    <div class="grid g23">
      <div class="card">
        <div class="card-h"><b>基本资料</b><span>姓名与手机号会展示在订单与任务中</span></div>
        <div class="pf">
          <div class="av">
            <el-avatar :size="76" :src="form.avatar || ''">{{ (form.realName || 'U').slice(0, 1) }}</el-avatar>
            <el-upload :show-file-list="false" :http-request="onUpload" accept="image/*">
              <el-button size="small" :loading="uploading" :icon="Upload">更换头像</el-button>
            </el-upload>
            <span class="tip">建议 1024×1024，JPG/WEBP</span>
          </div>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" class="grow">
            <el-form-item label="登录账号">
              <el-input :model-value="form.username" disabled />
            </el-form-item>
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="form.realName" maxlength="20" placeholder="请输入真实姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
            </el-form-item>
            <el-form-item label="角色">
              <span class="pill info">{{ form.roleName }}</span>
            </el-form-item>
            <el-form-item label="最后登录">
              <span class="num dim">{{ form.lastLoginAt ? fmt(form.lastLoginAt) : '—' }}</span>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <div>
        <div class="card">
          <div class="card-h"><b>修改密码</b><span>至少 6 位</span></div>
          <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="76px">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="当前登录密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwd.newPassword" type="password" show-password placeholder="不少于 6 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" plain :loading="changing" @click="changePwd">更新密码</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="card mt14">
          <div class="card-h"><b>账号说明</b></div>
          <div class="kv"><span class="k">数据范围</span><span class="v">{{ scopeText }}</span></div>
          <div class="kv"><span class="k">账号状态</span><span class="v">正常</span></div>
          <div class="kv"><span class="k">演示账号</span><span class="v">admin / admin123（店长）</span></div>
          <div class="kv"><span class="k">客服微信</span><span class="v">yuntaoruanjian</span></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, getCurrentInstance, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'
import { getProfile, updateProfile, changePassword, uploadFile } from '../api'
import { store } from '../store/user'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const saving = ref(false)
const changing = ref(false)
const uploading = ref(false)
const formRef = ref(null)
const pwdRef = ref(null)

const form = reactive({
  id: null,
  username: '',
  realName: '',
  phone: '',
  avatar: '',
  roleName: '',
  roleCode: '',
  lastLoginAt: null
})

const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const rules = {
  realName: [{ required: true, message: '请填写真实姓名', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (r, v, cb) => (v === pwd.newPassword ? cb() : cb(new Error('两次输入的密码不一致'))),
      trigger: 'blur'
    }
  ]
}

const scopeText = computed(() => {
  const m = {
    manager: '全部订单、套餐、摄影师、档期、结算与系统配置',
    photographer: '我的档期与自己负责的拍摄单',
    retoucher: '指派给我与待领取的修片任务',
    customer: '我的订单、在线选片与修片进度'
  }
  return m[form.roleCode] || '—'
})

async function load() {
  const res = await getProfile()
  Object.assign(form, res.data || {})
}

async function onUpload({ file }) {
  uploading.value = true
  try {
    const res = await uploadFile(file, 'avatar')
    form.avatar = res.data.url
    ElMessage.success('头像已上传，记得点保存')
  } finally {
    uploading.value = false
  }
}

async function save() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  saving.value = true
  try {
    await updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    store.setUser({ realName: form.realName, phone: form.phone, avatar: form.avatar })
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  const ok = await pwdRef.value.validate().catch(() => false)
  if (!ok) return
  changing.value = true
  try {
    await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已更新，下次登录请使用新密码')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.pf {
  display: flex;
  gap: 22px;
  align-items: flex-start;
}

.av {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  flex: 0 0 110px;
  padding-top: 4px;
}

.av .tip {
  font-size: 10.5px;
  color: var(--t3);
  text-align: center;
  line-height: 1.5;
}

.dim {
  color: var(--t3);
}
</style>
