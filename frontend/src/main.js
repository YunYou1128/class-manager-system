import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import './styles/common.css'
import App from './App.vue'
import router from './router'
import { useUserStore } from './stores/user'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn })

/**
 * 模板里直接用 $hasPerm('org:college:manage') 判断按钮是否显示。
 * 放在 globalProperties 是为了让只读页面不必每个都 import store。
 * 注意：这只是体验层，真正的权限判定在后端 @RequirePermission。
 */
app.config.globalProperties.$hasPerm = (code) => useUserStore(pinia).hasPerm(code)

app.mount('#app')
