import App from './App'
import { createSSRApp } from 'vue'

// uni-app Vue3 入口（编译为小程序/H5）
export function createApp() {
  const app = createSSRApp(App)
  return { app }
}
