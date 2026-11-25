<template>
  <div class="pw">
    <!-- 门户顶栏：白底 sticky，导航压在米白底上 -->
    <header class="phead">
      <div class="inner">
        <router-link to="/p/home" class="brand">
          <span class="logo"><el-icon><Camera /></el-icon></span>
          <div class="bt">
            <b>旅拍智约</b>
            <i>记录在路上的你</i>
          </div>
        </router-link>

        <nav class="pn">
          <router-link to="/p/home" :class="{ on: route.path === '/p/home' }">首页</router-link>
          <router-link to="/p/packages" :class="{ on: route.path.startsWith('/p/package') }">旅拍套餐</router-link>
          <router-link to="/p/orders" :class="{ on: route.path.startsWith('/p/order') || route.path.startsWith('/p/select') || route.path.startsWith('/p/progress') }">我的订单</router-link>
        </nav>

        <div class="grow"></div>

        <el-dropdown trigger="click" @command="onCommand">
          <div class="acct">
            <el-avatar :size="28" :src="store.avatar || ''">{{ initial }}</el-avatar>
            <span>{{ store.displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">我的资料</el-dropdown-item>
              <el-dropdown-item command="orders">我的订单</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>

    <main class="pmain">
      <router-view v-slot="{ Component }">
        <component :is="Component" />
      </router-view>
    </main>

    <footer class="pfoot">
      <div class="inner">
        <span>旅拍智约 · 旅拍预约与修片交付管理系统</span>
        <span>客服微信 yuntaoruanjian · 工作时间 9:00 - 21:00</span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { store } from '../store/user'
import { logout } from '../api'

const route = useRoute()
const router = useRouter()
const initial = computed(() => (store.displayName || 'C').slice(0, 1))

async function onCommand(cmd) {
  if (cmd === 'profile') router.push('/p/profile')
  if (cmd === 'orders') router.push('/p/orders')
  if (cmd === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    } catch (e) {
      return
    }
    try {
      await logout()
    } catch (e) {
      /* 忽略 */
    }
    store.clear()
    router.replace('/login')
  }
}
</script>

<style scoped>
.pw {
  min-height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--bg);
}

.phead {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--line);
}

.phead .inner,
.pfoot .inner {
  max-width: 1180px;
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 26px;
  height: 62px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 9px;
}

.brand .logo {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: var(--p);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 16px;
}

.brand .bt b {
  display: block;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.brand .bt i {
  font-style: normal;
  font-size: 10px;
  color: var(--t3);
  letter-spacing: 0.8px;
}

.pn {
  display: flex;
  gap: 22px;
  font-size: 13.5px;
  color: var(--t2);
}

.pn a {
  padding: 6px 0;
  position: relative;
}

.pn a.on {
  color: var(--p);
  font-weight: 600;
}

.pn a.on::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -19px;
  height: 2px;
  background: var(--warm);
  border-radius: 2px;
}

.acct {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  cursor: pointer;
}

.acct .el-icon {
  font-size: 12px;
  color: var(--t3);
}

.pmain {
  flex: 1;
}

.pfoot {
  border-top: 1px solid var(--line);
  background: #fff;
  margin-top: 30px;
}

.pfoot .inner {
  height: 56px;
  justify-content: space-between;
  font-size: 11.5px;
  color: var(--t3);
}
</style>
