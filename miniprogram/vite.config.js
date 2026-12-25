import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// uni-app 小程序端构建配置（Vue3 + Vite）
// 开发：npm run dev:mp-weixin 后用微信开发者工具导入 dist/dev/mp-weixin
export default defineConfig({
  plugins: [uni()]
})
