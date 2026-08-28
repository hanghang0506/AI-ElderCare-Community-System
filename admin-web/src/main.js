import { createApp } from 'vue'
import { createPinia } from 'pinia'
// ElMessage / ElMessageBox 由 JavaScript 直接调用，不经过组件自动引入，样式必须显式加载。
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import './styles/index.css'
import App from './App.vue'
import router from './router'
import { installPermissionDirective } from './directives/permission'

const app = createApp(App)
app.use(createPinia())
app.use(router)
installPermissionDirective(app)
app.mount('#app')
