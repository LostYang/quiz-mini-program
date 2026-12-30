<script setup>
// 我的：学员信息 + 今日概览 + 我的课程入口 + 退出登录
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { user as userState, isLoggedIn, logout } from '@/store/user'
import { apiStatsToday } from '@/api/stats'
import { formatDuration } from '@/utils/format'
import { resolveUrl } from '@/utils/request'

const logged = ref(false)
const today = ref(null)

onShow(() => {
  logged.value = isLoggedIn()
  if (logged.value) {
    loadToday()
  }
})

// 今日概览（FR-H01）
function loadToday() {
  apiStatsToday()
    .then((data) => {
      today.value = data
    })
    .catch(() => {})
}

const nickname = computed(() => (userState.value && userState.value.nickname) || '微信用户')
const avatar = computed(() => (userState.value && userState.value.avatar) || '')
// 头像可能是后端公开桶相对路径（/minio-avatar/..），小程序端拼 BASE_URL 绝对化
const avatarUrl = computed(() => (avatar.value ? resolveUrl(avatar.value) : ''))
const userId = computed(() => (userState.value && userState.value.userId) || '')
// FR-A10：手机号/身份证未绑齐时展示补绑横幅（静默登录不弹窗，改为常驻提示）
const needProfile = computed(() => !!(userState.value && userState.value.needProfile))

// 前往身份信息绑定页（FR-A10）
function goBindProfile() {
  uni.navigateTo({ url: '/pages/my/bind-profile' })
}

// 编辑资料（FR-J01 头像昵称 + FR-A02 手机号绑定）
function goProfile() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/profile' })
}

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

function goStats() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/stats' })
}

// 考试记录（FR-J08）：历史考试列表，点击看报告或继续进行中的考试
function goExamRecords() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/exam-records' })
}

// 我的收藏（FR-G06/G07）：题目收藏夹，可按课程筛选生成收藏练习
function goFavorites() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/favorites' })
}

// 我的笔记（FR-J06/G09）：题目笔记跨设备同步
function goNotes() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/notes' })
}

// 我的纠错（FR-AQ10）：纠错工单进度与处理回复
function goFeedback() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/feedback' })
}

// 我的订单（FR-I09/I10）
function goOrders() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/orders' })
}

// 兑换页为普通页面（已移出 tabBar），使用 navigateTo
function goRedeem() {
  uni.navigateTo({ url: '/pages/redeem/redeem' })
}

// 售后工单（FR-I13）
function goAfterSales() {
  if (!logged.value) {
    goLogin()
    return
  }
  uni.navigateTo({ url: '/pages/my/after-sales' })
}

// 联系客服：客服信息页（电话/微信号/服务时间/在线客服，FR-AC05）
function goService() {
  uni.navigateTo({ url: '/pages/my/service' })
}

// 设置（FR-J09）：清缓存/协议/账号注销
function goSettings() {
  uni.navigateTo({ url: '/pages/my/settings' })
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
    <!-- 学员信息卡（已登录点击进资料编辑：头像/昵称/手机号） -->
    <view class="user-card" @tap="logged ? goProfile() : goLogin()">
      <view class="avatar">
        <image v-if="avatarUrl" class="avatar-img" :src="avatarUrl" mode="aspectFill" />
        <view v-else class="avatar-holder">学</view>
      </view>
      <view class="user-info">
        <view class="nickname">{{ logged ? nickname : '未登录' }}</view>
        <view class="sub">{{ logged ? 'ID：' + userId : '点击登录后可兑换课程、同步学习记录' }}</view>
      </view>
      <view v-if="!logged" class="login-btn" @tap.stop="goLogin">登录</view>
      <view v-else class="edit-icon" @tap.stop="goProfile">编辑 ›</view>
    </view>

    <!-- 身份信息补绑横幅（FR-A10） -->
    <view v-if="logged && needProfile" class="bind-banner" @tap="goBindProfile">
      <view class="bind-icon">🪪</view>
      <view class="bind-text">
        <view class="bind-title">请绑定手机号与身份证号</view>
        <view class="bind-desc">用于机构实名核验，绑定后不再提醒</view>
      </view>
      <view class="bind-go">去绑定 ›</view>
    </view>

    <!-- 今日概览（登录后展示，点击进入学习统计） -->
    <view v-if="logged" class="today-card" @tap="goStats">
      <view class="today-head">
        <view class="today-title">今日学习</view>
        <view class="streak">
          <text class="streak-num">{{ today ? today.streakDays : 0 }}</text>
          <text>天</text>
        </view>
      </view>
      <view class="today-grid">
        <view class="today-item">
          <view class="today-num">{{ today ? today.answered : 0 }}</view>
          <view class="today-label">今日答题</view>
        </view>
        <view class="today-item">
          <view class="today-num">{{ today ? today.accuracy : 0 }}%</view>
          <view class="today-label">正确率</view>
        </view>
        <view class="today-item">
          <view class="today-num">{{ formatDuration(today ? today.studySeconds : 0) }}</view>
          <view class="today-label">学习时长</view>
        </view>
      </view>
    </view>

    <!-- 功能菜单 -->
    <view class="menu">
      <view class="menu-item" @tap="goStats">
        <view class="menu-icon">📊</view>
        <view class="menu-text">学习统计</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goCourses">
        <view class="menu-icon">📚</view>
        <view class="menu-text">我的课程</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goExamRecords">
        <view class="menu-icon">📝</view>
        <view class="menu-text">考试记录</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goFavorites">
        <view class="menu-icon">⭐</view>
        <view class="menu-text">我的收藏</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goNotes">
        <view class="menu-icon">📒</view>
        <view class="menu-text">我的笔记</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goFeedback">
        <view class="menu-icon">✏️</view>
        <view class="menu-text">我的纠错</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goOrders">
        <view class="menu-icon">🧾</view>
        <view class="menu-text">我的订单</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goRedeem">
        <view class="menu-icon">🎟️</view>
        <view class="menu-text">兑换码开课</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goAfterSales">
        <view class="menu-icon">🛠️</view>
        <view class="menu-text">售后工单</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goService">
        <view class="menu-icon">💬</view>
        <view class="menu-text">联系客服</view>
        <view class="arrow">›</view>
      </view>
      <view class="menu-item" @tap="goSettings">
        <view class="menu-icon">⚙️</view>
        <view class="menu-text">设置</view>
        <view class="arrow">›</view>
      </view>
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

.edit-icon {
  font-size: 24rpx;
  color: #a0a6b0;
}

.bind-banner {
  margin-top: 30rpx;
  background: #fff7e8;
  border: 1rpx solid #ffe1b8;
  border-radius: 20rpx;
  padding: 26rpx 32rpx;
  display: flex;
  align-items: center;
}

.bind-icon {
  font-size: 40rpx;
  margin-right: 20rpx;
}

.bind-text {
  flex: 1;
  min-width: 0;
}

.bind-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #8a5b00;
}

.bind-desc {
  font-size: 22rpx;
  color: #b08a45;
  margin-top: 6rpx;
}

.bind-go {
  font-size: 24rpx;
  color: #c07b00;
  flex-shrink: 0;
}

.today-card {
  margin-top: 30rpx;
  background: linear-gradient(135deg, #2f6bff, #6f9bff);
  border-radius: 20rpx;
  padding: 30rpx 32rpx;
}

.today-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.today-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #ffffff;
}

.streak {
  display: flex;
  align-items: baseline;
  color: rgba(255, 255, 255, 0.85);
  font-size: 22rpx;
}

.streak-num {
  font-size: 40rpx;
  font-weight: 700;
  color: #ffffff;
  margin-right: 4rpx;
}

.today-grid {
  display: flex;
  margin-top: 24rpx;
}

.today-item {
  flex: 1;
  text-align: center;
}

.today-num {
  font-size: 36rpx;
  font-weight: 700;
  color: #ffffff;
}

.today-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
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
