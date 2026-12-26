import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import {
  ArrowDown,
  Bell,
  ChatDotSquare,
  CircleCheck,
  CircleCheckFilled,
  Close,
  DataAnalysis,
  Fold,
  Grid,
  Iphone,
  Key,
  Link,
  List,
  Lock,
  Menu,
  Message,
  Monitor,
  Plus,
  Postcard,
  Promotion,
  Refresh,
  Search,
  Service,
  Star,
  StarFilled,
  Timer,
  Tools,
  User,
  Wallet
} from '@element-plus/icons-vue'

import 'element-plus/dist/index.css'
import '@fontsource/space-grotesk/500.css'
import '@fontsource/space-grotesk/600.css'
import '@fontsource/space-grotesk/700.css'
import '@fontsource/noto-sans-sc/400.css'
import '@fontsource/noto-sans-sc/500.css'
import '@fontsource/noto-sans-sc/700.css'
import '@fontsource/noto-sans-sc/900.css'
import './styles/base.css'
import './styles/element.css'

import App from './App.vue'
import router from './router'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
// 仅注册项目实际使用的图标，避免把整套图标库打进首屏包
const icons = {
  ArrowDown, Bell, ChatDotSquare, CircleCheck, CircleCheckFilled, Close, DataAnalysis, Fold, Grid, Iphone,
  Key, Link, List, Lock, Menu, Message, Monitor, Plus, Postcard, Promotion, Refresh, Search, Service, Star,
  StarFilled, Timer, Tools, User, Wallet
}
for (const [name, component] of Object.entries(icons)) {
  app.component(name, component)
}
app.mount('#app')
