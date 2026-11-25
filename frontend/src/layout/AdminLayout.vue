<template>
  <div class="shell">
    <!-- 侧边栏：深墨蓝紫，按角色分组导航 -->
    <aside class="side">
      <div class="brand">
        <span class="logo">
          <el-icon><Camera /></el-icon>
        </span>
        <div class="bt">
          <b>旅拍智约</b>
          <i>TRAVEL SHOT</i>
        </div>
      </div>

      <nav class="nav">
        <template v-for="g in groups" :key="g.title">
          <div class="gt" v-if="g.items.length">{{ g.title }}</div>
          <router-link
            v-for="it in g.items"
            :key="it.path"
            :to="it.path"
            class="item"
            :class="{ on: isOn(it.path) }"
          >
            <el-icon><component :is="it.icon" /></el-icon>
            <span>{{ it.name }}</span>
            <em v-if="it.badge">{{ it.badge }}</em>
          </router-link>
        </template>
      </nav>

      <div class="me">
        <el-avatar :size="30" :src="store.avatar || ''">{{ initial }}</el-avatar>
        <div class="mi">
          <b>{{ store.displayName }}</b>
          <i>{{ store.roleName }}</i>
        </div>
        <el-tooltip content="退出登录" placement="top">
          <el-icon class="out" @click="doLogout"><SwitchButton /></el-icon>
        </el-tooltip>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main">
      <header class="top">
        <div class="crumb">
          <span>{{ groupOf(route.path) }}</span>
          <el-icon><ArrowRight /></el-icon>
          <b>{{ route.meta.title || '工作台' }}</b>
        </div>
        <div class="grow"></div>
        <span class="rtag" :class="store.roleCode">{{ store.roleName }}</span>
        <el-tooltip :content="notice ? notice.title : '暂无公告'" placement="bottom">
          <el-badge :value="store.alertCount || 0" :hidden="!store.alertCount" :offset="[-2, 2]">
            <el-icon class="bell"><Bell /></el-icon>
          </el-badge>
        </el-tooltip>
        <el-dropdown trigger="click" @command="onCommand">
          <div class="acct">
            <el-avatar :size="28" :src="store.avatar || ''">{{ initial }}</el-avatar>
            <span>{{ store.displayName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <section class="content">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { store } from '../store/user'
import { logout, noticeList } from '../api'

const route = useRoute()
const router = useRouter()
const notice = ref(null)

const initial = computed(() => (store.displayName || 'U').slice(0, 1))

/** 角色 → 导航分组。菜单管理不进导航（硬性要求第 12 条） */
const NAV = {
  manager: [
    {
      title: '经营',
      items: [
        { name: '工作台', path: '/dashboard', icon: 'Odometer' },
        { name: '套餐管理', path: '/packages', icon: 'Tickets' },
        { name: '摄影师管理', path: '/photographers', icon: 'Camera' },
        { name: '档期管理', path: '/slots', icon: 'Calendar' },
        { name: '统计分析', path: '/stats', icon: 'PieChart' }
      ]
    },
    {
      title: '业务',
      items: [
        { name: '订单管理', path: '/orders', icon: 'Document' },
        { name: '选片审核', path: '/selections', icon: 'PictureFilled' },
        { name: '修片派单', path: '/retouch', icon: 'MagicStick' },
        { name: '交付管理', path: '/deliveries', icon: 'Files' },
        { name: '返工管理', path: '/reworks', icon: 'RefreshLeft' }
      ]
    },
    {
      title: '财务与系统',
      items: [
        { name: '结算管理', path: '/settlements', icon: 'Wallet' },
        { name: '公告管理', path: '/notices', icon: 'Bell' },
        { name: '用户管理', path: '/users', icon: 'User' },
        { name: '角色管理', path: '/roles', icon: 'Setting' }
      ]
    }
  ],
  photographer: [
    {
      title: '我的工作',
      items: [
        { name: '我的档期', path: '/my-slots', icon: 'Calendar' },
        { name: '我的拍摄单', path: '/my-shoots', icon: 'Document' }
      ]
    },
    { title: '账号', items: [{ name: '个人中心', path: '/profile', icon: 'User' }] }
  ],
  retoucher: [
    {
      title: '我的工作',
      items: [{ name: '修片任务', path: '/my-tasks', icon: 'MagicStick' }]
    },
    { title: '账号', items: [{ name: '个人中心', path: '/profile', icon: 'User' }] }
  ]
}

const groups = computed(() => {
  const raw = NAV[store.roleCode] || NAV.manager
  return raw.map((g) => ({
    title: g.title,
    items: g.items.filter((it) => {
      if (store.isManager) return true
      return true
    })
  }))
})

function isOn(path) {
  return route.path === path || route.path.startsWith(path + '/')
}

function groupOf(path) {
  for (const g of groups.value) {
    if (g.items.some((it) => it.path === path)) return g.title
  }
  return '旅拍智约'
}

async function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'logout') doLogout()
}

async function doLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await logout()
  } catch (e) {
    /* 令牌可能已过期，忽略 */
  }
  store.clear()
  router.replace('/login')
}

onMounted(async () => {
  if (!store.menus.length) store.loadMenus().catch(() => {})
  try {
    const res = await noticeList()
    const list = res.data || []
    notice.value = list[0] || null
    store.alertCount = list.length
  } catch (e) {
    /* 公告非关键路径 */
  }
})
</script>

<style scoped>
.shell {
  display: flex;
  height: 100%;
  overflow: hidden;
}

/* ---------- 侧边栏 ---------- */
.side {
  width: 216px;
  flex: 0 0 216px;
  background: linear-gradient(180deg, #232e4d, #2b365a 62%, #26304f);
  display: flex;
  flex-direction: column;
  color: #cdd3e6;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 18px 14px;
}

.brand .logo {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.12);
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 16px;
}

.brand .bt b {
  display: block;
  font-size: 14.5px;
  color: #fff;
  letter-spacing: 0.5px;
}

.brand .bt i {
  font-style: normal;
  font-size: 9.5px;
  letter-spacing: 1.6px;
  color: #7d87a8;
}

.nav {
  flex: 1;
  overflow-y: auto;
  padding: 4px 10px 10px;
}

.nav::-webkit-scrollbar {
  width: 0;
}

.gt {
  font-size: 10.5px;
  letter-spacing: 1.4px;
  color: #6b769a;
  padding: 12px 8px 6px;
}

.item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 9px;
  height: 34px;
  padding: 0 10px;
  border-radius: 7px;
  font-size: 13px;
  color: #c3cae0;
  margin-bottom: 2px;
  transition: background 0.16s ease, color 0.16s ease;
}

.item .el-icon {
  font-size: 15px;
}

.item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

.item.on {
  background: #3a4a78;
  color: #fff;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.1);
}

.item.on::before {
  content: '';
  position: absolute;
  left: 0;
  width: 2px;
  height: 16px;
  background: #e08a3c;
  border-radius: 0 2px 2px 0;
}

.item em {
  margin-left: auto;
  font-style: normal;
  font-size: 10.5px;
  background: #e08a3c;
  color: #fff;
  border-radius: 999px;
  padding: 0 6px;
}

.me {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 12px 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.me .mi b {
  display: block;
  font-size: 12.5px;
  color: #fff;
}

.me .mi i {
  font-style: normal;
  font-size: 11px;
  color: #8b95b4;
}

.me .out {
  margin-left: auto;
  color: #8b95b4;
  cursor: pointer;
  font-size: 15px;
}

.me .out:hover {
  color: #fff;
}

/* ---------- 主区域 ---------- */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.top {
  height: 58px;
  flex: 0 0 58px;
  background: #fff;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--t3);
}

.crumb b {
  color: var(--t1);
  font-weight: 600;
  font-size: 13.5px;
}

.crumb .el-icon {
  font-size: 12px;
}

.rtag {
  font-size: 11.5px;
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--pl);
  color: var(--p);
}

.rtag.photographer {
  background: var(--icel);
  color: #1f6e8c;
}

.rtag.retoucher {
  background: var(--warml);
  color: #a86426;
}

.bell {
  font-size: 17px;
  color: var(--t2);
  cursor: pointer;
}

.acct {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--t1);
  cursor: pointer;
  padding-left: 4px;
}

.acct .el-icon {
  font-size: 12px;
  color: var(--t3);
}

.content {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px 26px;
}
</style>
