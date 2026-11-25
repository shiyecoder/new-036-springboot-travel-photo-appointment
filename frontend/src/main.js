import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import './styles/index.css'
import { formatTime, formatDate } from './utils/format'

const app = createApp(App)

// 全局时间格式化：全系统统一调用（硬性要求第 9 条）
app.config.globalProperties.$fmt = formatTime
app.config.globalProperties.$fmtDate = formatDate

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(ElementPlus, { locale: zhCn })
app.use(router)
app.mount('#app')
