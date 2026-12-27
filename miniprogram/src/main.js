import App from './App'
import { createSSRApp } from 'vue'
import { loginByWechat } from '@/store/user'
import { setSilentRelogin } from '@/utils/request'

// 注入静默重登处理器（FR-A05 登录态续期）：会话过期时请求层先无感续期重放，失败才回登录页
setSilentRelogin(loginByWechat)

// uni-app Vue3 入口（编译为小程序/H5）
export function createApp() {
  const app = createSSRApp(App)
  return { app }
}
