<script setup>
// 设置（FR-J09）：清除缓存 + 协议入口 + 账号注销（FR-A06/J12，入口在设置并说明删除范围与保留期限）
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { isLoggedIn, clearLocalLogin } from '@/store/user'
import { apiUserDeletion } from '@/api/user'
import { getToken, setToken, getUser, setUser } from '@/utils/auth'

// 本地缓存占用（KB）
const cacheSize = ref(0)
const logged = ref(false)

onShow(() => {
  logged.value = isLoggedIn()
  loadCacheSize()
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

// 账号注销：先说明删除范围与保留期限，再输入「注销」二次确认
function goDeletion() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.showModal({
    title: '账号注销',
    content:
      '注销后，你的学习进度、学时、练习与考试记录、收藏、错题本、课程授权及身份资料将被永久删除，无法恢复；订单与支付流水等交易记录将依法保留。确定继续吗？',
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
</style>
