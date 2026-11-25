<template>
  <div class="portal-wrap">
    <div class="ph-head">
      <div>
        <h2>全部旅拍套餐</h2>
        <p>共 {{ list.length }} 个在售套餐，价格从低到高排列</p>
      </div>
      <div class="grow"></div>
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="搜索套餐名称" clearable :prefix-icon="Search" @keyup.enter="load" @clear="load" />
        <el-select v-model="q.city" placeholder="全部城市" clearable @change="load">
          <el-option v-for="c in options.cities" :key="c" :label="c" :value="c" />
        </el-select>
        <el-select v-model="q.style" placeholder="全部风格" clearable @change="load">
          <el-option v-for="s in options.styles" :key="s" :label="s" :value="s" />
        </el-select>
      </div>
    </div>

    <div v-if="list.length" class="grid g3 mt14">
      <router-link v-for="p in list" :key="p.id" :to="'/p/package/' + p.id" class="pcard">
        <div class="ph">
          <img :src="p.coverImage" :alt="p.name" />
          <span class="badge">{{ p.city }}</span>
        </div>
        <div class="pb">
          <div class="nm">{{ p.name }}</div>
          <div class="sp">{{ p.style }} · {{ p.days }} 天 · 精修 {{ p.refinedCount }} 张</div>
          <div class="fr">
            <div class="pr">{{ money(p.price) }}<em>起</em></div>
            <span class="chip">查看详情</span>
          </div>
        </div>
      </router-link>
    </div>
    <div v-else class="card mt14 empty">没有符合条件的套餐，换个城市或风格试试</div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { publicPackages, publicPackageOptions } from '../../api'
import { money } from '../../utils/format'

const route = useRoute()
const list = ref([])
const options = reactive({ cities: [], styles: [] })
const q = reactive({ keyword: '', city: '', style: '' })

async function load() {
  const res = await publicPackages({
    keyword: q.keyword || undefined,
    city: q.city || undefined,
    style: q.style || undefined
  })
  list.value = res.data || []
}

onMounted(async () => {
  if (route.query.city) q.city = String(route.query.city)
  load()
  const res = await publicPackageOptions()
  options.cities = res.data.cities || []
  options.styles = res.data.styles || []
})
</script>

<style scoped>
.ph-head {
  display: flex;
  align-items: flex-end;
  gap: 12px;
  margin-bottom: 4px;
}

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

.pcard .ph {
  position: relative;
  height: 168px;
}

.pcard .ph img {
  height: 168px;
}

.badge {
  position: absolute;
  left: 10px;
  top: 10px;
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--p);
  font-weight: 500;
}
</style>
