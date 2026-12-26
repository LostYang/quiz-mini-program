<script setup>
// 我的：学员信息 + 我的课程入口 + 退出登录
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { user as userState, isLoggedIn, logout } from '@/store/user'

const logged = ref(false)

onShow(() => {
  logged.value = isLoggedIn()
})

const nickname = computed(() => (userState.value && userState.value.nickname) || '微信用户')
const avatar = computed(() => (userState.value && userState.value.avatar) || '')
const userId = computed(() => (userState.value && userState.value.userId) || '')

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function goCourses() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/courses' })
}

// 兑换页为普通页面（已移出 tabBar），使用 navigateTo
function goRedeem() {
  uni.navigateTo({ url: '/pages/redeem/redeem' })
}

function handleLogout() {
  uni.showModal({
    title: '提示',
    content: '确定退出登录吗？',
    async success(res) {
      if (res.confirm) {
        await logout()
        logged.value = isLoggedIn()
        uni.showToast({ title: '已退出登录', icon: 'none' })
      }
    }
  })
}
</script>

<template>
  <view class="page">
    <!-- 学员信息卡 -->
    <view class="user-card" @tap="logged ? '' : goLogin()">
      <view class="avatar">
        <image v-if="avatar" class="avatar-img" :src="avatar" mode="aspectFill" />
        <view v-else class="avatar-holder">学</view>
      </view>
      <view class="user-info">
        <view class="nickname">{{ logged ? nickname : '未登录' }}</view>
        <view class="sub">{{ logged ? 'ID：' + userId : '点击登录后可兑换课程、同步学习记录' }}</view>
      </view>
      <view v-if="!logged" class="login-btn" @tap.stop="goLogin">登录</view>
    </view>

    <!-- 功能菜单 -->
    <view class="menu">
      <view class="menu-item" @tap="goCourses">
        <view class="menu-icon">📚</view>
        <view class="menu-text">我的课程</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goRedeem">
        <view class="menu-icon">🎟️</view>
        <view class="menu-text">兑换码开课</view>
        <view class="arrow">›</view>
      </view>
      <button class="menu-item contact" open-type="contact">
        <view class="menu-icon">💬</view>
        <view class="menu-text">联系客服</view>
        <view class="arrow">›</view>
      </button>
    </view>

    <!-- 退出登录 -->
    <view v-if="logged" class="logout" @tap="handleLogout">退出登录</view>
  </view>
</template>

<style scoped>
.page {
  padding: 30rpx 24rpx;
}

.user-card {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 40rpx 32rpx;
}

.avatar {
  width: 110rpx;
  height: 110rpx;
  border-radius: 50%;
  overflow: hidden;
  flex-shrink: 0;
  background: linear-gradient(135deg, #2f6bff, #6f9bff);
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-img {
  width: 100%;
  height: 100%;
}

.avatar-holder {
  color: #ffffff;
  font-size: 44rpx;
}

.user-info {
  flex: 1;
  margin-left: 24rpx;
  min-width: 0;
}

.nickname {
  font-size: 34rpx;
  font-weight: 700;
  color: #26282c;
}

.sub {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 10rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.login-btn {
  background: #2f6bff;
  color: #ffffff;
  font-size: 26rpx;
  padding: 10rpx 32rpx;
  border-radius: 999rpx;
}

.menu {
  margin-top: 30rpx;
  background: #ffffff;
  border-radius: 20rpx;
  overflow: hidden;
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 30rpx 32rpx;
  border-bottom: 1rpx solid #f2f3f6;
  background: #ffffff;
}

.menu-item:last-child {
  border-bottom: none;
}

.contact {
  width: 100%;
  border-radius: 0;
  margin: 0;
  line-height: inherit;
  text-align: left;
  font-size: inherit;
}

.contact::after {
  border: none;
}

.menu-icon {
  font-size: 34rpx;
  margin-right: 20rpx;
}

.menu-text {
  flex: 1;
  font-size: 28rpx;
  color: #26282c;
}

.arrow {
  color: #c3c8d1;
  font-size: 32rpx;
}

.logout {
  margin-top: 40rpx;
  background: #ffffff;
  border-radius: 20rpx;
  text-align: center;
  padding: 26rpx;
  color: #ff5b2e;
  font-size: 28rpx;
}
</style>
