import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// uni-app 小程序端构建配置（Vue3 + Vite）
// 开发：npm run dev:mp-weixin 后用微信开发者工具导入 dist/dev/mp-weixin
// H5 本地联调：/api 走同源代理转发到本机 ruoyi-admin（8080），规避跨域与浏览器环境的直连限制
// 视频播放：后端签名 URL 的 publicEndpoint 指向 /minio-video，同源代理转发到本机 MinIO（9100），
// changeOrigin 会把 Host 改回 127.0.0.1:9100 以匹配 SigV4 签名，rewrite 去掉前缀保证签名 path 一致
export default defineConfig({
  plugins: [uni()],
  server: {
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/minio-video': {
        target: 'http://127.0.0.1:9100',
        changeOrigin: true,
        rewrite: (p) => p.replace(/^\/minio-video/, '')
      },
      // 头像公开桶（匿名只读）：代理转发本机 MinIO，rewrite 去掉代理前缀、保留 bucket 段
      '/minio-avatar': {
        target: 'http://127.0.0.1:9100',
        changeOrigin: true,
        rewrite: (p) => p.replace(/^\/minio-avatar/, '')
      }
    }
  }
})
