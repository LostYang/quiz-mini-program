<script>
import { silentLogin } from '@/store/user'

export default {
  onLaunch() {
    // 启动静默登录：无 token 时以 wx.login code 换取学员会话；
    // 失败不阻塞（游客可浏览课程，兑换/我的课程时再引导登录）
    silentLogin()
  }
}
</script>

<style>
page {
  background-color: #f5f6f8;
  color: #26282c;
  font-size: 28rpx;
}
</style>
