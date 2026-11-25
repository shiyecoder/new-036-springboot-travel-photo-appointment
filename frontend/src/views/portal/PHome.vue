<template>
  <div class="portal-wrap">
    <!-- Hero：米白底 + 影像压顶 -->
    <section class="hero">
      <div class="hl">
        <span class="eyebrow">TRAVEL SHOT · {{ new Date().getFullYear() }}</span>
        <h2>把路上的光<br />留成一本相册</h2>
        <p>
          选套餐、挑摄影师、定档期、门店跟妆，一拍一档、拍完即传原片。
          在线上挑自己的精修片，修完先看带水印预览，确认后拿高清成片。
        </p>
        <div class="ha">
          <router-link to="/p/packages">
            <el-button type="primary" size="large">浏览旅拍套餐</el-button>
          </router-link>
          <router-link to="/p/orders">
            <el-button size="large" plain>我的订单</el-button>
          </router-link>
        </div>
        <div class="hmeta">
          <div><b>{{ home.photographers || 0 }}</b><span>签约摄影师</span></div>
          <div><b>{{ (home.cities || []).length }}</b><span>服务城市</span></div>
          <div><b>{{ pkgCount }}</b><span>在售套餐</span></div>
        </div>
      </div>
      <div class="hr">
        <div class="ph p1"><img :src="hero[0]" alt="旅拍作品" /></div>
        <div class="ph p2"><img :src="hero[1]" alt="旅拍作品" /></div>
        <div class="ph p3"><img :src="hero[2]" alt="旅拍作品" /></div>
      </div>
    </section>

    <!-- 热门套餐 -->
    <section class="sec">
      <div class="sh">
        <h3>热门套餐</h3>
        <span>按价格从低到高，随时可改期</span>
        <div class="grow"></div>
        <router-link to="/p/packages" class="more">查看全部 <el-icon><ArrowRight /></el-icon></router-link>
      </div>
      <div class="grid g3">
        <router-link v-for="p in home.packages || []" :key="p.id" :to="'/p/package/' + p.id" class="pcard">
          <div class="ph"><img :src="p.coverImage" :alt="p.name" /></div>
          <div class="pb">
            <div class="nm">{{ p.name }}</div>
            <div class="sp">
              <el-icon><LocationInformation /></el-icon>{{ p.city }} · {{ p.days }} 天 · 精修 {{ p.refinedCount }} 张
            </div>
            <div class="fr">
              <div class="pr">{{ money(p.price) }}<em>起</em></div>
              <span class="chip">{{ p.style }}</span>
            </div>
          </div>
        </router-link>
      </div>
    </section>

    <!-- 城市 + 公告 -->
    <section class="sec grid g23">
      <div class="card">
        <div class="card-h"><b>服务城市</b><span>点城市筛选当地摄影师</span></div>
        <div class="cities">
          <router-link
            v-for="c in home.cities || []"
            :key="c.city"
            :to="{ path: '/p/packages', query: { city: c.city } }"
            class="city"
          >
            <b>{{ c.city }}</b>
            <span>{{ c.photographers }} 位摄影师</span>
          </router-link>
        </div>
      </div>
      <div class="card">
        <div class="card-h"><b>门店公告</b><span>共 {{ (notices || []).length }} 条</span></div>
        <div v-if="(notices || []).length" class="nlist">
          <div v-for="n in notices" :key="n.id" class="ni">
            <span class="dot"></span>
            <div>
              <b>{{ n.title }}</b>
              <p>{{ n.content }}</p>
              <i>{{ fmt(n.publishAt) }}</i>
            </div>
          </div>
        </div>
        <div v-else class="empty">暂无公告</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { getCurrentInstance, onMounted, ref } from 'vue'
import { ArrowRight, LocationInformation } from '@element-plus/icons-vue'
import { publicHome, publicNotices, publicPackages } from '../../api'
import { money } from '../../utils/format'

const { proxy } = getCurrentInstance()
const fmt = proxy.$fmt

const hero = [
  '/uploads/seed/work/02.jpg',
  '/uploads/seed/work/06.jpg',
  '/uploads/seed/work/10.jpg'
]

const home = ref({})
const notices = ref([])

const pkgCount = ref(0)

onMounted(async () => {
  const [h, n, p] = await Promise.all([publicHome(), publicNotices(), publicPackages()])
  home.value = h.data || {}
  notices.value = n.data || []
  pkgCount.value = (p.data || []).length
})
</script>

<style scoped>
.hero {
  display: flex;
  gap: 30px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 30px 34px;
  box-shadow: var(--shadow);
  overflow: hidden;
}

.hero .hl {
  flex: 1.05;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.eyebrow {
  font-size: 10.5px;
  letter-spacing: 2.4px;
  color: var(--warm);
  font-weight: 600;
}

.hero h2 {
  font-size: 31px;
  line-height: 1.45;
  font-weight: 600;
  margin: 12px 0 0;
  color: var(--pd);
  letter-spacing: 0.5px;
}

.hero p {
  font-size: 13px;
  color: var(--t2);
  line-height: 1.95;
  margin: 14px 0 0;
  max-width: 430px;
}

.ha {
  display: flex;
  gap: 10px;
  margin-top: 22px;
}

.hmeta {
  display: flex;
  gap: 30px;
  margin-top: 26px;
  padding-top: 18px;
  border-top: 1px solid var(--line2);
}

.hmeta b {
  display: block;
  font-size: 20px;
  font-weight: 600;
  color: var(--p);
  font-variant-numeric: tabular-nums;
}

.hmeta span {
  font-size: 11.5px;
  color: var(--t3);
}

.hero .hr {
  flex: 0 0 380px;
  position: relative;
  min-height: 300px;
}

.hero .ph {
  position: absolute;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 12px 30px rgba(35, 46, 77, 0.18);
  border: 5px solid #fbf9f6;
}

.hero .ph img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.hero .p1 {
  width: 62%;
  height: 66%;
  left: 0;
  top: 4%;
  transform: rotate(-4deg);
  z-index: 2;
}

.hero .p2 {
  width: 46%;
  height: 46%;
  right: 0;
  top: 0;
  transform: rotate(5deg);
}

.hero .p3 {
  width: 48%;
  height: 52%;
  right: 4%;
  bottom: 0;
  transform: rotate(-3deg);
  z-index: 3;
}

.sec {
  margin-top: 26px;
}

.sh {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  margin-bottom: 14px;
}

.sh h3 {
  font-size: 18px;
  font-weight: 600;
  margin: 0;
}

.sh span {
  font-size: 12px;
  color: var(--t3);
  padding-bottom: 2px;
}

.more {
  font-size: 12.5px;
  color: var(--p);
  display: flex;
  align-items: center;
  gap: 3px;
}

.pcard .sp {
  display: flex;
  align-items: center;
  gap: 4px;
}

.cities {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.city {
  border: 1px solid var(--line);
  border-radius: 9px;
  padding: 12px 13px;
  transition: border-color 0.16s ease, background 0.16s ease;
}

.city:hover {
  border-color: var(--p);
  background: #fbfaf8;
}

.city b {
  display: block;
  font-size: 14px;
  font-weight: 600;
}

.city span {
  font-size: 11.5px;
  color: var(--t3);
}

.nlist {
  display: flex;
  flex-direction: column;
  gap: 13px;
}

.ni {
  display: flex;
  gap: 9px;
}

.ni .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--warm);
  margin-top: 6px;
  flex: 0 0 auto;
}

.ni b {
  font-size: 13px;
  font-weight: 500;
}

.ni p {
  font-size: 12px;
  color: var(--t2);
  line-height: 1.75;
  margin: 3px 0 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.ni i {
  font-style: normal;
  font-size: 11px;
  color: var(--t3);
}
</style>
