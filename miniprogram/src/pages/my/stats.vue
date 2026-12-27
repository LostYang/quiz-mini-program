<script setup>
// 学习统计：今日概览 + 累计统计 + 课程进度（需求 §6.10）
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { isLoggedIn } from '@/store/user'
import { apiStatsToday, apiStatsSummary, apiStatsCourses } from '@/api/stats'
import { formatDuration } from '@/utils/format'

const logged = ref(false)
const loading = ref(false)
const today = ref(null)
const summary = ref(null)
const courses = ref([])

onShow(() => {
  logged.value = isLoggedIn()
  if (logged.value) {
    load()
  }
})

function load() {
  loading.value = true
  Promise.all([apiStatsToday(), apiStatsSummary(), apiStatsCourses()])
    .then(([t, s, c]) => {
      today.value = t
      summary.value = s
      courses.value = c || []
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

// 最近学习时间格式化：MM-DD HH:mm
function formatTime(time) {
  if (!time) {
    return ''
  }
  const d = new Date(time)
  const pad = (n) => (n < 10 ? '0' + n : '' + n)
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

// 题库进度百分比
function progressOf(item) {
  if (!item.questionTotal) {
    return 0
  }
  return Math.min(100, Math.round((item.answered / item.questionTotal) * 100))
}

function goCourse(item) {
  uni.navigateTo({ url: '/pages/course/detail?id=' + item.courseId })
}
</script>

<template>
  <view class="page">
    <!-- 未登录引导 -->
    <view v-if="!logged" class="login-guide" @tap="goLogin">
      <view class="guide-icon">📊</view>
      <view class="guide-text">登录后查看你的学习统计</view>
      <view class="guide-btn">去登录</view>
    </view>

    <template v-else>
      <!-- 今日概览 -->
      <view class="card today-card">
        <view class="card-title-row">
          <view class="card-title">今日概览</view>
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

      <!-- 累计统计 -->
      <view class="card">
        <view class="card-title">累计统计</view>
        <view class="summary-grid">
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.totalAnswered : 0 }}</view>
            <view class="summary-label">累计答题</view>
          </view>
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.accuracy : 0 }}%</view>
            <view class="summary-label">总正确率</view>
          </view>
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.wrongCount : 0 }}</view>
            <view class="summary-label">待消灭错题</view>
          </view>
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.favoriteCount : 0 }}</view>
            <view class="summary-label">收藏题目</view>
          </view>
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.examCount : 0 }}</view>
            <view class="summary-label">模拟考试</view>
          </view>
          <view class="summary-item">
            <view class="summary-num">{{ summary ? summary.examPassedCount : 0 }}</view>
            <view class="summary-label">考试及格</view>
          </view>
        </view>
      </view>

      <!-- 课程进度 -->
      <view class="card">
        <view class="card-title">课程进度</view>
        <view v-if="!loading && !courses.length" class="empty">还没有学习中的课程，去首页选一门课开始吧</view>
        <view v-for="item in courses" :key="item.courseId" class="course-item" @tap="goCourse(item)">
          <image class="course-cover" :src="item.cover" mode="aspectFill" />
          <view class="course-body">
            <view class="course-name">{{ item.courseName }}</view>
            <view class="course-progress">
              <view class="progress-bar">
                <view class="progress-inner" :style="{ width: progressOf(item) + '%' }" />
              </view>
              <view class="progress-text">{{ item.answered }}/{{ item.questionTotal }} 题</view>
            </view>
            <view class="course-meta">
              <text>正确率 {{ item.accuracy }}%</text>
              <text>考试 {{ item.examCount }} 次</text>
              <text v-if="item.lastStudyAt">{{ formatTime(item.lastStudyAt) }}</text>
            </view>
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
  min-height: 100vh;
  background: #f5f6fa;
}

.login-guide {
  display: flex;
  flex-direction: column;
  align-items: center;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 80rpx 32rpx;
}

.guide-icon {
  font-size: 64rpx;
}

.guide-text {
  margin-top: 20rpx;
  font-size: 28rpx;
  color: #7a8290;
}

.guide-btn {
  margin-top: 30rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 28rpx;
  padding: 14rpx 60rpx;
  border-radius: 999rpx;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 30rpx;
  margin-bottom: 24rpx;
}

.card-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.today-card {
  background: linear-gradient(135deg, #2f6bff, #6f9bff);
}

.today-card .card-title {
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
  margin-top: 26rpx;
}

.today-item {
  flex: 1;
  text-align: center;
}

.today-num {
  font-size: 40rpx;
  font-weight: 700;
  color: #ffffff;
}

.today-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-grid {
  display: flex;
  flex-wrap: wrap;
  margin-top: 10rpx;
}

.summary-item {
  width: 33.33%;
  text-align: center;
  padding: 24rpx 0;
}

.summary-num {
  font-size: 36rpx;
  font-weight: 700;
  color: #26282c;
}

.summary-label {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #7a8290;
}

.empty {
  text-align: center;
  color: #9aa2af;
  font-size: 26rpx;
  padding: 60rpx 0;
}

.course-item {
  display: flex;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f2f3f6;
}

.course-item:last-child {
  border-bottom: none;
}

.course-cover {
  width: 160rpx;
  height: 108rpx;
  border-radius: 12rpx;
  background: #eef1f6;
  flex-shrink: 0;
}

.course-body {
  flex: 1;
  margin-left: 20rpx;
  min-width: 0;
}

.course-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-progress {
  display: flex;
  align-items: center;
  margin-top: 16rpx;
}

.progress-bar {
  flex: 1;
  height: 12rpx;
  background: #eef1f6;
  border-radius: 999rpx;
  overflow: hidden;
}

.progress-inner {
  height: 100%;
  background: linear-gradient(90deg, #2f6bff, #6f9bff);
  border-radius: 999rpx;
}

.progress-text {
  margin-left: 16rpx;
  font-size: 22rpx;
  color: #7a8290;
  flex-shrink: 0;
}

.course-meta {
  display: flex;
  gap: 24rpx;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #9aa2af;
}
</style>
