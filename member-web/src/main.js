import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  Badge, Button, Cell, CellGroup, Checkbox, CheckboxGroup, DatePicker, Divider,
  Empty, Field, Form, Icon, Image as VanImage, List, Loading, NavBar, NoticeBar,
  Picker, Popup, Progress, PullRefresh, Radio, RadioGroup, Search, Skeleton,
  Stepper, SwipeCell, Tab, Tabbar, TabbarItem, Tabs, Tag, Uploader,
} from 'vant'
import 'vant/lib/index.css'
import './styles/index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
const vantComponents = [
  Badge, Button, Cell, CellGroup, Checkbox, CheckboxGroup, DatePicker, Divider,
  Empty, Field, Form, Icon, VanImage, List, Loading, NavBar, NoticeBar, Picker,
  Popup, Progress, PullRefresh, Radio, RadioGroup, Search, Skeleton, Stepper,
  SwipeCell, Tab, Tabbar, TabbarItem, Tabs, Tag, Uploader,
]
vantComponents.forEach((component) => app.use(component))
app.use(createPinia()).use(router).mount('#app')
