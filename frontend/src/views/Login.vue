<template>
  <div class="lw">
    <!-- 左侧影像墙：用真实种子图做暗房质感，右侧登录表单 -->
    <div class="lshot">
      <img class="bg" :src="bg" alt="旅拍主题背景" />
      <div class="veil"></div>
      <div class="grain"></div>
      <div class="cap">
        <span class="eyebrow">TRAVEL SHOT STUDIO</span>
        <h2>把路上的光<br />留成一本相册</h2>
        <p>套餐预约 · 档期锁定 · 在线选片 · 修片交付 · 返工跟踪，一条链路走完旅拍全流程。</p>
        <div class="tags">
          <span>三亚 / 大理 / 厦门 / 青岛</span>
          <span>6 位签约摄影师</span>
          <span>平均 12 天交付</span>
        </div>
      </div>
    </div>

    <div class="lform">
      <div class="box">
        <div class="brand">
          <span class="logo"><el-icon><Camera /></el-icon></span>
          <div>
            <b>旅拍智约</b>
            <i>旅拍预约与修片交付管理系统</i>
          </div>
        </div>

        <h1>登录</h1>
        <p class="sub">店长、摄影师、修图师进后台；客户进选片门户。</p>

        <el-form ref="formRef" :model="form" :rules="rules" @submit.prevent="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" size="large" placeholder="登录账号" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              size="large"
              placeholder="登录密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-button type="primary" size="large" class="btn" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="demo">
          <span class="dt">演示账号（点击填入）</span>
          <div class="dlist">
            <button v-for="a in accounts" :key="a.u" type="button" @click="fill(a)">
              <b>{{ a.n }}</b>
              <i>{{ a.u }} / {{ a.p }}</i>
            </button>
          </div>
        </div>

        <div class="foot">© 2026 旅拍智约 · 客服微信 yuntaoruanjian</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { login } from '../api'
import { store } from '../store/user'

// 主题背景图放在 public/ 下，走绝对路径引用，打包后仍在 dist 根目录
const bg = '/login-bg.jpg'

const router = useRouter()
const route = useRoute()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

const accounts = [
  { n: '店长', u: 'admin', p: 'admin123' },
  { n: '摄影师', u: 'chenyu', p: '123456' },
  { n: '修图师', u: 'zhoumu', p: '123456' },
  { n: '客户', u: 'c01', p: '123456' }
]

function fill(a) {
  form.username = a.u
  form.password = a.p
}

async function submit() {
  const ok = await formRef.value.validate().catch(() => false)
  if (!ok) return
  loading.value = true
  try {
    const res = await login({ username: form.username, password: form.password })
    store.setLogin(res.data)
    ElMessage.success('欢迎回来，' + (res.data.userInfo.realName || res.data.userInfo.username))
    const target = route.query.redirect
    if (store.isCustomer) {
      router.replace(target && String(target).startsWith('/p') ? String(target) : '/p/home')
    } else {
      router.replace(target && !String(target).startsWith('/p') ? String(target) : '/dashboard')
    }
  } catch (e) {
    /* 错误提示已由拦截器统一弹出 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.lw {
  min-height: 100%;
  display: flex;
  background: var(--bg);
}

/* ---------- 左：主题背景图 ---------- */
.lshot {
  flex: 1.15;
  position: relative;
  overflow: hidden;
  background: #1a2038;
  min-width: 420px;
}

.lshot .bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 62% center;
}

.lshot .veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(20, 26, 45, 0.1) 0%, rgba(20, 26, 45, 0.42) 55%, rgba(17, 22, 38, 0.92) 100%);
}

/* 细颗粒，模拟相纸质感 */
.lshot .grain {
  position: absolute;
  inset: 0;
  opacity: 0.18;
  background-image: radial-gradient(rgba(255, 255, 255, 0.35) 0.5px, transparent 0.6px);
  background-size: 3px 3px;
  mix-blend-mode: overlay;
}

.cap {
  position: absolute;
  left: 52px;
  right: 52px;
  bottom: 52px;
  color: #fff;
}

.eyebrow {
  font-size: 10.5px;
  letter-spacing: 2.8px;
  color: #e08a3c;
  font-weight: 600;
}

.cap h2 {
  font-size: 32px;
  line-height: 1.45;
  font-weight: 600;
  margin: 12px 0 0;
  letter-spacing: 0.6px;
}

.cap p {
  color: #c3cbe0;
  font-size: 13px;
  line-height: 1.9;
  margin: 14px 0 0;
  max-width: 430px;
}

.cap .tags {
  display: flex;
  gap: 8px;
  margin-top: 18px;
  flex-wrap: wrap;
}

.cap .tags span {
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.14);
  color: #e3e7f3;
}

/* ---------- 右：表单 ---------- */
.lform {
  flex: 0 0 470px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 30px;
}

.box {
  width: 100%;
  max-width: 336px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 30px;
}

.brand .logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--p);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 17px;
}

.brand b {
  display: block;
  font-size: 15.5px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.brand i {
  font-style: normal;
  font-size: 11px;
  color: var(--t3);
}

h1 {
  font-size: 22px;
  font-weight: 600;
  margin: 0;
}

.sub {
  font-size: 12.5px;
  color: var(--t3);
  margin: 8px 0 22px;
  line-height: 1.7;
}

.btn {
  width: 100%;
  height: 42px;
  font-size: 14px;
  letter-spacing: 3px;
  margin-top: 4px;
}

.demo {
  margin-top: 26px;
  border-top: 1px dashed var(--line);
  padding-top: 16px;
}

.dt {
  font-size: 11.5px;
  color: var(--t3);
}

.dlist {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}

.dlist button {
  text-align: left;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: 8px;
  padding: 7px 10px;
  cursor: pointer;
  transition: border-color 0.16s ease, background 0.16s ease;
}

.dlist button:hover {
  border-color: var(--p);
  background: #fbfaf8;
}

.dlist button b {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--t1);
}

.dlist button i {
  font-style: normal;
  font-size: 10.5px;
  color: var(--t3);
  font-variant-numeric: tabular-nums;
}

.foot {
  margin-top: 24px;
  font-size: 11px;
  color: var(--t3);
}

@media (max-width: 1080px) {
  .lshot {
    display: none;
  }
  .lform {
    flex: 1;
  }
}
</style>
