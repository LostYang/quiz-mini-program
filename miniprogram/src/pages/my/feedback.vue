<script setup>
// 我的纠错（FR-AQ10 闭环）：学员提交的纠错工单列表，含处理状态与回复
import { ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { apiFeedbackMine } from '@/api/feedback'
import { getToken } from '@/utils/auth'

const TYPE_NAMES = {
  ANSWER: '答案错误',
  ANALYSIS: '解析错误',
  TYPO: '错别字',
  IMAGE: '图片问题',
  OTHER: '其他'
}
// 状态：PENDING 处理中 / ACCEPTED 已采纳 / REJECTED 未采纳 / CLOSED 已关闭
const STATUS_INFO = {
  PENDING: { label: '处理中', cls: 'pending' },
  ACCEPTED: { label: '已采纳', cls: 'accepted' },
  REJECTED: { label: '未采纳', cls: 'rejected' },
  CLOSED: { label: '已关闭', cls: 'closed' }
}

const list = ref([])
const loading = ref(true)
const logged = ref(false)

onShow(() => {
  load()
})

onPullDownRefresh(() => {
  load().finally(() => uni.stopPullDownRefresh())
})

async function load() {
  logged.value = !!getToken()
  if (!logged.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    // 一次拉全量（学员纠错量级小），倒序返回
    list.value = await apiFeedbackMine({ pageNum: 1, pageSize: 999 })
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function statusInfo(s) {
  return STATUS_INFO[s] || { label: s || '—', cls: '' }
}

function formatDate(t) {
  if (!t) return ''
  const d = new Date(String(t).replace(/-/g, '/'))
  const pad = (n) => (n < 10 ? '0' + n : '' + n)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<template>
  <view class="page">
    <!-- 未登录 -->
    <view v-if="!logged" class="empty">
      <view class="empty-text">登录后可查看纠错记录</view>
      <button class="login-btn" @tap="goLogin">去登录</button>
    </view>

    <template v-else>
      <template v-if="list.length">
        <view class="count">共 {{ list.length }} 条纠错</view>
        <view v-for="f in list" :key="f.id" class="item">
          <view class="item-head">
            <view class="tag">{{ TYPE_NAMES[f.type] || '其他' }}</view>
            <view class="status" :class="statusInfo(f.status).cls">
              {{ statusInfo(f.status).label }}
            </view>
          </view>
          <view class="stem">{{ f.questionStem }}</view>
          <view class="content">{{ f.content }}</view>
          <!-- 处理回复（FR-AQ10） -->
          <view v-if="f.reply" class="reply">
            <view class="reply-title">处理回复</view>
            <view class="reply-text">{{ f.reply }}</view>
            <view class="reply-time">{{ formatDate(f.handledAt) }}</view>
          </view>
          <view class="time">提交于 {{ formatDate(f.createdAt) }}</view>
        </view>
      </template>

      <!-- 空态 -->
      <view v-else-if="!loading" class="empty">
        <view class="empty-text">暂无纠错记录</view>
        <view class="empty-tip">做题时点击题目卡上的「纠错」即可提交</view>
      </view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
}

.count {
  font-size: 24rpx;
  color: #a0a6b0;
}

.item {
  margin-top: 20rpx;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 24rpx;
}

.item-head {
  display: flex;
  align-items: center;
}

.tag {
  color: #2f6bff;
  background: #e8efff;
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 6rpx;
}

.status {
  margin-left: auto;
  font-size: 22rpx;
  padding: 4rpx 16rpx;
  border-radius: 999rpx;
}

.status.pending {
  color: #ff8f1f;
  background: #fff3e8;
}

.status.accepted {
  color: #17b26a;
  background: #e6f8ef;
}

.status.rejected {
  color: #7a8290;
  background: #f2f3f6;
}

.status.closed {
  color: #7a8290;
  background: #f2f3f6;
}

.stem {
  margin-top: 16rpx;
  font-size: 26rpx;
  color: #3d4148;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}

.content {
  margin-top: 12rpx;
  background: #f8f9fb;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  font-size: 24rpx;
  color: #5b616b;
  line-height: 1.6;
}

.reply {
  margin-top: 16rpx;
  background: #e6f8ef;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
}

.reply-title {
  font-size: 22rpx;
  font-weight: 600;
  color: #17b26a;
}

.reply-text {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #3d4148;
  line-height: 1.6;
}

.reply-time {
  margin-top: 8rpx;
  font-size: 22rpx;
  color: #a0a6b0;
}

.time {
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #a0a6b0;
}

.empty {
  padding: 120rpx 0;
  text-align: center;
}

.empty-text {
  font-size: 28rpx;
  color: #5a6070;
}

.empty-tip {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #a0a6b0;
}

.login-btn {
  margin-top: 30rpx;
  width: 40%;
  background: #2f6bff;
  color: #ffffff;
  font-size: 28rpx;
  border-radius: 999rpx;
}
</style>
