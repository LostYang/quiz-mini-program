<script setup>
// 设置（FR-J09）：清除缓存 + 协议入口 + 账号注销（FR-A06/J12，入口在设置并说明删除范围与保留期限）
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { isLoggedIn, clearLocalLogin } from '@/store/user'
import { apiUserDeletion } from '@/api/user'
import { apiSubscribeTemplates, apiSubscribeReport } from '@/api/subscribe'
import { getToken, setToken, getUser, setUser } from '@/utils/auth'

// 本地缓存占用（KB）
const cacheSize = ref(0)
const logged = ref(false)
// 消息订阅场景（FR-K03：学习提醒/考试提醒/新课上线）
const subscribeScenes = ref([])

onShow(() => {
  logged.value = isLoggedIn()
  loadCacheSize()
  loadSubscribes()
})

function loadCacheSize() {
  try {
    const info = uni.getStorageInfoSync()
    cacheSize.value = info.currentSize || 0
  } catch (e) {
    cacheSize.value = 0
  }
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

// 清除缓存：清空本地存储后恢复登录态（学习记录在后端，不受影响）
function clearCache() {
  uni.showModal({
    title: '清除缓存',
    content: '将清除图片等本地缓存，不影响登录态与学习记录，确定清除吗？',
    success(res) {
      if (!res.confirm) {
        return
      }
      const token = getToken()
      const profile = getUser()
      try {
        uni.clearStorageSync()
      } catch (e) {
        // 个别平台清理失败不影响主流程
      }
      if (token) setToken(token)
      if (profile) setUser(profile)
      loadCacheSize()
      uni.showToast({ title: '已清除', icon: 'success' })
    }
  })
}

// 协议查看（复用协议详情页，后台可配置内容）
function goAgreement(type) {
  uni.navigateTo({ url: '/pages/agreement/detail?type=' + type })
}

// 消息订阅（FR-K03）：加载可订阅场景与当前剩余额度
async function loadSubscribes() {
  if (!logged.value) {
    subscribeScenes.value = []
    return
  }
  try {
    subscribeScenes.value = (await apiSubscribeTemplates()) || []
  } catch (e) {
    subscribeScenes.value = []
  }
}

// 场景状态文案：模板未配置时不可发起授权
function sceneExtra(s) {
  if (!s.templateId) return '模板配置中'
  return s.times > 0 ? `可接收 ${s.times} 次` : '未订阅'
}

// 一键订阅：拉起微信一次性订阅授权（微信规则：必须由用户点击触发），
// accept 的场景逐个上报后端累计额度，每次授权可接收一条对应提醒
function subscribeAll() {
  if (!logged.value) {
    goLogin()
    return
  }
  const available = subscribeScenes.value.filter((s) => s.templateId)
  if (!available.length) {
    uni.showToast({ title: '订阅模板配置中，敬请期待', icon: 'none' })
    return
  }
  uni.requestSubscribeMessage({
    tmplIds: available.map((s) => s.templateId),
    async success(res) {
      let accepted = 0
      for (const s of available) {
        if (res[s.templateId] === 'accept') {
          accepted++
          try {
            await apiSubscribeReport({ scene: s.scene, accept: true })
          } catch (e) {
            // 单场景上报失败不阻断其余场景
          }
        }
      }
      if (accepted > 0) {
        uni.showToast({ title: '订阅成功，到期前会提醒你', icon: 'none' })
      } else {
        uni.showToast({ title: '未开启任何提醒', icon: 'none' })
      }
      loadSubscribes()
    },
    fail() {
      // 用户关闭授权弹窗或环境不支持：静默处理
    }
  })
}

// 账号注销：先说明删除范围与保留期限，再输入「注销」二次确认
function goDeletion() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.showModal({
    title: '账号注销',
    content:
      '注销后，你的学习进度、学时、练习与考试记录、收藏、错题本、笔记、订阅记录、课程授权及身份资料将被永久删除，无法恢复；订单与支付流水等交易记录将依法保留。确定继续吗？',
    confirmText: '继续注销',
    confirmColor: '#ff5b2e',
    success(res) {
      if (!res.confirm) {
        return
      }
      uni.showModal({
        title: '最终确认',
        editable: true,
        placeholderText: '请输入「注销」二字确认',
        confirmText: '确认注销',
        confirmColor: '#ff5b2e',
        async success(res2) {
          if (!res2.confirm) {
            return
          }
          if (res2.content !== '注销') {
            uni.showToast({ title: '输入不正确，已取消注销', icon: 'none' })
            return
          }
          try {
            // 成功后后端已销毁会话，本地仅做清理（避免再触发登出请求被静默重登）
            await apiUserDeletion()
          } catch (e) {
            return
          }
          clearLocalLogin()
          uni.showToast({ title: '账号已注销', icon: 'none' })
          setTimeout(() => {
            uni.reLaunch({ url: '/pages/index/index' })
          }, 800)
        }
      })
    }
  })
}
</script>

<template>
  <view class="page">
    <!-- 消息订阅（FR-K03：学习提醒/考试提醒/新课上线，用户主动订阅） -->
    <view class="group">
      <view class="group-title">消息订阅</view>
      <view class="item" v-for="s in subscribeScenes" :key="s.scene">
        <view class="item-text">{{ s.name }}</view>
        <view class="item-extra">{{ sceneExtra(s) }}</view>
      </view>
      <view class="subscribe-btn-wrap" v-if="subscribeScenes.length">
        <button class="subscribe-btn" @tap="subscribeAll">一键订阅提醒</button>
        <view class="subscribe-tip">微信为一次性订阅：每授权一次可接收一条对应提醒</view>
      </view>
    </view>

    <view class="group">
      <view class="item" @tap="clearCache">
        <view class="item-text">清除缓存</view>
        <view class="item-extra">{{ cacheSize }}KB</view>
        <view class="arrow">›</view>
      </view>
    </view>

    <view class="group">
      <view class="item" @tap="goAgreement('USER')">
        <view class="item-text">用户服务协议</view>
        <view class="arrow">›</view>
      </view>
      <view class="item" @tap="goAgreement('PRIVACY')">
        <view class="item-text">隐私政策</view>
        <view class="arrow">›</view>
      </view>
    </view>

    <view class="group">
      <view class="item" @tap="goDeletion">
        <view class="item-text danger">账号注销</view>
        <view class="arrow">›</view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
  min-height: 100vh;
  background: #f5f6fa;
}

.group {
  background: #ffffff;
  border-radius: 20rpx;
  margin-bottom: 24rpx;
  overflow: hidden;
}

.item {
  display: flex;
  align-items: center;
  padding: 30rpx 32rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.item:last-child {
  border-bottom: none;
}

.item-text {
  flex: 1;
  font-size: 28rpx;
  color: #26282c;
}

.item-text.danger {
  color: #ff5b2e;
}

.item-extra {
  font-size: 24rpx;
  color: #9aa2af;
  margin-right: 12rpx;
}

.arrow {
  color: #c3c8d1;
  font-size: 32rpx;
}

.group-title {
  padding: 26rpx 32rpx 6rpx;
  font-size: 24rpx;
  color: #9aa2af;
}

.subscribe-btn-wrap {
  padding: 20rpx 32rpx 28rpx;
}

.subscribe-btn {
  background: #2f6bff;
  color: #ffffff;
  font-size: 28rpx;
  line-height: 80rpx;
  height: 80rpx;
  border-radius: 40rpx;
  margin: 0;
}

.subscribe-btn::after {
  border: none;
}

.subscribe-tip {
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #9aa2af;
  text-align: center;
}
</style>
