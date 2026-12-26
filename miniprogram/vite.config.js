import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// uni-app 小程序端构建配置（Vue3 + Vite）
// 开发：npm run dev:mp-weixin 后用微信开发者工具导入 dist/dev/mp-weixin
// H5 本地联调：/api 走同源代理转发到本机 ruoyi-admin（8080），规避跨域与浏览器环境的直连限制
export default defineConfig({
  plugins: [uni()],
  server: {
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  }
})
