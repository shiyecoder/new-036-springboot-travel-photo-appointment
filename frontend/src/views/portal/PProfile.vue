<template>
  <div class="portal-wrap">
    <div class="ph-head">
      <h2>我的</h2>
      <p>维护联系方式，方便门店与你确认拍摄细节</p>
    </div>

    <div class="grid g23 mt14">
      <div class="card">
        <div class="card-h"><b>基本资料</b><span>姓名与手机号会展示在订单中</span></div>
        <div class="pf">
          <div class="av">
            <el-avatar :size="72" :src="form.avatar || ''">{{ (form.realName || 'C').slice(0, 1) }}</el-avatar>
            <el-upload :show-file-list="false" :http-request="onUpload" accept="image/*">
              <el-button size="small" :loading="uploading">更换头像</el-button>
            </el-upload>
          </div>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="82px" class="grow">
            <el-form-item label="登录账号">
              <el-input :model-value="form.username" disabled />
            </el-form-item>
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="form.realName" maxlength="20" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" maxlength="11" />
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
              <el-input v-model="pwd.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwd.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="pwd.confirm" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" plain :loading="changing" @click="changePwd">更新密码</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="card mt14">
          <div class="card-h"><b>联系我们</b></div>
          <div class="kv"><span class="k">客服微信</span><span class="v">yuntaoruanjian</span></div>
          <div class="kv"><span class="k">工作时间</span><span class="v">9:00 - 21:00</span></div>
          <div class="kv"><span class="k">改期说明</span><span class="v">订单进入修片前可取消并释放档期</span></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile, changePassword, uploadFile } from '../../api'
import { store } from '../../store/user'

const saving = ref(false)
const changing = ref(false)
const uploading = ref(false)
const formRef = ref(null)
const pwdRef = ref(null)

const form = reactive({ id: null, username: '', realName: '', phone: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const rules = {
  realName: [{ required: true, message: '请填写姓名', trigger: 'blur' }],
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
    ElMessage.success('密码已更新')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
  } finally {
    changing.value = false
  }
}

onMounted(async () => {
  const res = await getProfile()
  Object.assign(form, res.data || {})
})
</script>

<style scoped>
.ph-head h2 {
  font-size: 21px;
  font-weight: 600;
  margin: 0;
  color: var(--pd);
}

.ph-head p {
  font-size: 12.5px;
  color: var(--t3);
  margin: 6px 0 0;
}

.pf {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}

.av {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  flex: 0 0 100px;
}
</style>
