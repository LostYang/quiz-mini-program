<script setup>
// 考试记录（FR-J08）：历史考试列表——试卷、时间、状态、成绩、是否及格、用时
// 进行中点击继续考试（后端 start 恢复会话），已交卷点击查看成绩报告
import { ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { isLoggedIn } from '@/store/user'
import { apiExamAttempts } from '@/api/quiz'
import { formatDuration } from '@/utils/format'

const logged = ref(false)
const loading = ref(false)
const attempts = ref([])

onShow(() => {
  logged.value = isLoggedIn()
  if (logged.value) {
    // onShow 刷新：交卷/报告页返回后列表状态与成绩即时更新
    load()
  }
})

onPullDownRefresh(() => {
  if (logged.value) {
    load().finally(() => uni.stopPullDownRefresh())
  } else {
    uni.stopPullDownRefresh()
  }
})

async function load() {
  loading.value = true
  try {
    attempts.value = (await apiExamAttempts()) || []
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

// 状态文案：IN_PROGRESS 进行中 / SUBMITTED 已交卷 / AUTO_SUBMITTED 超时自动交卷
function statusText(item) {
  if (item.status === 'IN_PROGRESS') return '进行中'
  if (item.status === 'AUTO_SUBMITTED') return '超时交卷'
  return '已交卷'
}

function isDone(item) {
  return item.status !== 'IN_PROGRESS'
}

// 点击：进行中恢复考试（后端按蓝图返回进行中会话），已交卷看成绩报告
function goItem(item) {
  if (isDone(item)) {
    uni.navigateTo({ url: '/pages/quiz/report?attemptId=' + item.id })
  } else {
    uni.navigateTo({ url: '/pages/quiz/exam?blueprintId=' + item.blueprintId })
  }
}

// 时间展示：交卷后显示交卷时间，进行中显示开始时间
function timeText(item) {
  return isDone(item) ? item.submittedAt || item.startedAt : item.startedAt
}

// 实际用时：交卷时间 - 开始时间（秒）；进行中不展示
function costText(item) {
  if (!isDone(item) || !item.submittedAt || !item.startedAt) return ''
  // iOS 兼容：日期字符串的 '-' 替换为 '/'
  const end = new Date(String(item.submittedAt).replace(/-/g, '/')).getTime()
  const start = new Date(String(item.startedAt).replace(/-/g, '/')).getTime()
  if (isNaN(end) || isNaN(start) || end <= start) return ''
  return '用时 ' + formatDuration((end - start) / 1000)
}
</script>

<template>
  <view class="page">
    <!-- 未登录引导 -->
    <view v-if="!logged" class="login-guide" @tap="goLogin">
      <view class="guide-icon">📝</view>
      <view class="guide-text">登录后查看你的考试记录</view>
      <view class="guide-btn">去登录</view>
    </view>

    <template v-else>
      <view v-if="!loading && !attempts.length" class="empty">
        暂无考试记录，去课程里参加模拟考试吧
      </view>

      <view v-for="item in attempts" :key="item.id" class="exam-card" @tap="goItem(item)">
        <view class="exam-head">
          <view class="exam-name">{{ item.blueprintName }}</view>
          <view class="exam-status" :class="{ doing: !isDone(item) }">{{ statusText(item) }}</view>
        </view>
        <view class="exam-body">
          <template v-if="isDone(item)">
            <view class="exam-score">
              <text class="score-num" :class="{ fail: item.passed === false }">{{ item.score }}</text>
              <text class="score-total">/ {{ item.totalScore }}</text>
              <text class="passed" :class="item.passed ? 'ok' : 'no'">{{ item.passed ? '及格' : '未及格' }}</text>
            </view>
            <view class="exam-sub">及格线 {{ item.passScore }} 分</view>
          </template>
          <view v-else class="exam-remaining">剩余 {{ formatDuration(item.remainingSeconds) }}</view>
        </view>
        <view class="exam-foot">
          <view class="exam-meta">
            <text>{{ timeText(item) }}</text>
            <text v-if="costText(item)">{{ costText(item) }}</text>
          </view>
          <view class="exam-go">{{ isDone(item) ? '查看报告' : '继续考试' }} ›</view>
        </view>
      </view>

      <view v-if="loading" class="loading">加载中…</view>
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

.empty {
  text-align: center;
  color: #9aa2af;
  font-size: 26rpx;
  padding: 120rpx 0;
  background: #ffffff;
  border-radius: 20rpx;
}

.exam-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
}

.exam-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.exam-name {
  flex: 1;
  min-width: 0;
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.exam-status {
  flex-shrink: 0;
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #9aa2af;
}

.exam-status.doing {
  color: #2f6bff;
}

.exam-body {
  margin-top: 18rpx;
  padding-bottom: 16rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.exam-score {
  display: flex;
  align-items: baseline;
}

.score-num {
  font-size: 44rpx;
  font-weight: 700;
  color: #17b26a;
}

.score-num.fail {
  color: #ff5b2e;
}

.score-total {
  font-size: 24rpx;
  color: #9aa2af;
  margin-left: 6rpx;
}

.passed {
  margin-left: 20rpx;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.passed.ok {
  color: #17b26a;
  background: rgba(23, 178, 106, 0.1);
}

.passed.no {
  color: #ff5b2e;
  background: rgba(255, 91, 46, 0.1);
}

.exam-sub {
  margin-top: 10rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.exam-remaining {
  font-size: 28rpx;
  font-weight: 600;
  color: #2f6bff;
}

.exam-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
}

.exam-meta {
  display: flex;
  gap: 24rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.exam-go {
  color: #2f6bff;
  font-size: 24rpx;
}

.loading {
  text-align: center;
  color: #9aa2af;
  font-size: 24rpx;
  padding: 20rpx 0;
}
</style>
