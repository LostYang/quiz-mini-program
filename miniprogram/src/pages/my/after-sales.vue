<script setup>
// 售后工单（FR-I13）：提交 + 我的工单列表（含客服回复）
// 范围：视频无法播放/账号换绑/课程未解锁/内容错误/其他；客服处理，不涉及退款
import { ref } from 'vue'
import { onLoad, onShow, onReachBottom } from '@dcloudio/uni-app'
import { isLoggedIn } from '@/store/user'
import { apiAfterSalesCreate, apiAfterSalesList } from '@/api/afterSales'

const PAGE_SIZE = 10

const TYPES = [
  { value: 'VIDEO', label: '视频无法播放' },
  { value: 'UNLOCKED', label: '课程未解锁' },
  { value: 'ACCOUNT', label: '账号换绑' },
  { value: 'CONTENT', label: '内容错误' },
  { value: 'OTHER', label: '其他问题' }
]

const logged = ref(false)
const loading = ref(false)
const submitting = ref(false)
const tickets = ref([])
const total = ref(0)
const pageNum = ref(1)
const finished = ref(false)

// 表单：类型 + 描述；可选关联（从订单详情进入时携带）
const formType = ref('VIDEO')
const formContent = ref('')
const relatedOrderId = ref(null)
const relatedCourseId = ref(null)

onLoad((query) => {
  if (query && query.orderId) {
    relatedOrderId.value = query.orderId
  }
  if (query && query.courseId) {
    relatedCourseId.value = query.courseId
  }
})

onShow(() => {
  logged.value = isLoggedIn()
  if (logged.value) {
    refresh()
  }
})

onReachBottom(() => {
  if (logged.value) {
    load()
  }
})

function refresh() {
  pageNum.value = 1
  tickets.value = []
  finished.value = false
  load()
}

async function load() {
  if (loading.value || finished.value) {
    return
  }
  loading.value = true
  try {
    const data = await apiAfterSalesList({ pageNum: pageNum.value, pageSize: PAGE_SIZE })
    const rows = (data && data.rows) || []
    tickets.value = tickets.value.concat(rows)
    total.value = (data && data.total) || 0
    if (tickets.value.length >= total.value || rows.length < PAGE_SIZE) {
      finished.value = true
    } else {
      pageNum.value++
    }
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function pickType(t) {
  formType.value = t.value
}

async function submit() {
  const content = (formContent.value || '').trim()
  if (content.length < 5) {
    uni.showToast({ title: '请至少描述 5 个字', icon: 'none' })
    return
  }
  if (submitting.value) {
    return
  }
  submitting.value = true
  try {
    const data = {
      type: formType.value,
      content
    }
    if (relatedOrderId.value) {
      data.orderId = relatedOrderId.value
    }
    if (relatedCourseId.value) {
      data.courseId = relatedCourseId.value
    }
    await apiAfterSalesCreate(data)
    uni.showToast({ title: '已提交，客服会尽快处理', icon: 'success' })
    formContent.value = ''
    formType.value = 'VIDEO'
    refresh()
  } catch (e) {
    // 失败已在请求层 toast（未完结工单上限/限流等）
  } finally {
    submitting.value = false
  }
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function typeLabel(type) {
  const hit = TYPES.find((t) => t.value === type)
  return hit ? hit.label : type
}

// 状态徽配色：待处理红 / 处理中橙 / 已解决绿 / 已关闭灰
function statusClass(status) {
  if (status === 'RESOLVED') {
    return 'resolved'
  }
  if (status === 'PROCESSING') {
    return 'processing'
  }
  if (status === 'CLOSED') {
    return 'closed'
  }
  return 'open'
}

// 售后规则协议（后台可配置，FR-AC06）
function goAfterSalesRule() {
  uni.navigateTo({ url: '/pages/agreement/detail?type=AFTER_SALES' })
}
</script>

<template>
  <view class="page">
    <!-- 未登录引导 -->
    <view v-if="!logged" class="login-guide" @tap="goLogin">
      <view class="guide-icon">🛠️</view>
      <view class="guide-text">登录后可提交并查看售后工单</view>
      <view class="guide-btn">去登录</view>
    </view>

    <template v-else>
      <!-- 提交工单 -->
      <view class="card form-card">
        <view class="card-title">提交售后工单</view>
        <view class="form-tip">
          课程为虚拟内容，开通后不支持退款；技术问题、课程未解锁、内容错误等可提交工单，客服会尽快处理。
          <text class="form-tip-link" @tap.stop="goAfterSalesRule">查看《售后规则》›</text>
        </view>
        <view v-if="relatedOrderId" class="related">已关联当前订单（提交后便于客服核对支付信息）</view>

        <view class="field-label">问题类型</view>
        <view class="type-grid">
          <view
            v-for="t in TYPES"
            :key="t.value"
            class="type-tag"
            :class="{ active: formType === t.value }"
            @tap="pickType(t)"
          >
            {{ t.label }}
          </view>
        </view>

        <view class="field-label">问题描述</view>
        <textarea
          v-model="formContent"
          class="content-input"
          placeholder="请描述遇到的问题（如：课时 3 播放到一半卡住、购买后课程未解锁），至少 5 个字"
          maxlength="1000"
        />

        <view class="submit-btn" :class="{ disabled: submitting }" @tap="submit">
          {{ submitting ? '提交中…' : '提交工单' }}
        </view>
      </view>

      <!-- 我的工单 -->
      <view class="list-head">
        <text class="list-title">我的工单</text>
        <text class="list-count">共 {{ total }} 条</text>
      </view>

      <view v-if="!loading && !tickets.length" class="empty">
        暂无工单记录
      </view>

      <view v-for="ticket in tickets" :key="ticket.id" class="card ticket-card">
        <view class="ticket-head">
          <view class="ticket-no">{{ ticket.ticketNo }}</view>
          <view class="ticket-status" :class="statusClass(ticket.status)">
            {{ ticket.statusText || ticket.status }}
          </view>
        </view>
        <view class="ticket-type">
          <text class="type-badge">{{ typeLabel(ticket.type) }}</text>
          <text v-if="ticket.courseName" class="ticket-course">{{ ticket.courseName }}</text>
        </view>
        <view class="ticket-content">{{ ticket.content }}</view>
        <view v-if="ticket.reply" class="ticket-reply">
          <view class="reply-label">客服回复</view>
          <view class="reply-text">{{ ticket.reply }}</view>
        </view>
        <view class="ticket-time">{{ ticket.createdAt }}</view>
      </view>

      <view v-if="loading" class="loading">加载中…</view>
      <view v-else-if="tickets.length && finished" class="loaded-all">共 {{ total }} 条工单</view>
    </template>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx 24rpx 40rpx;
  min-height: 100vh;
  background: #f5f6fa;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
}

.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.form-tip {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #9aa2af;
  line-height: 1.7;
}

.form-tip-link {
  color: #2f6bff;
}

.related {
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 8rpx;
  padding: 10rpx 16rpx;
}

.field-label {
  margin-top: 24rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #26282c;
}

.type-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 16rpx;
}

.type-tag {
  font-size: 24rpx;
  color: #5a6472;
  background: #f2f3f6;
  border-radius: 999rpx;
  padding: 10rpx 28rpx;
}

.type-tag.active {
  background: #2f6bff;
  color: #ffffff;
}

.content-input {
  width: 100%;
  min-height: 160rpx;
  background: #f7f8fa;
  border-radius: 12rpx;
  padding: 20rpx;
  margin-top: 16rpx;
  font-size: 26rpx;
  color: #26282c;
  box-sizing: border-box;
}

.submit-btn {
  margin-top: 28rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 600;
  text-align: center;
  border-radius: 999rpx;
  padding: 20rpx 0;
}

.submit-btn.disabled {
  opacity: 0.6;
}

.list-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10rpx 8rpx 20rpx;
}

.list-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
}

.list-count {
  font-size: 22rpx;
  color: #9aa2af;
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
  padding: 60rpx 0;
  background: #ffffff;
  border-radius: 20rpx;
}

.ticket-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.ticket-no {
  font-size: 24rpx;
  color: #9aa2af;
}

.ticket-status {
  font-size: 24rpx;
  font-weight: 600;
}

.ticket-status.open {
  color: #ff5b2e;
}

.ticket-status.processing {
  color: #ff7a45;
}

.ticket-status.resolved {
  color: #17b26a;
}

.ticket-status.closed {
  color: #9aa2af;
}

.ticket-type {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 18rpx;
}

.type-badge {
  font-size: 22rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  padding: 6rpx 18rpx;
}

.ticket-course {
  font-size: 22rpx;
  color: #7a8290;
}

.ticket-content {
  margin-top: 16rpx;
  font-size: 26rpx;
  color: #26282c;
  line-height: 1.6;
  word-break: break-all;
}

.ticket-reply {
  margin-top: 16rpx;
  background: #f2f7ff;
  border-radius: 12rpx;
  padding: 18rpx 20rpx;
}

.reply-label {
  font-size: 22rpx;
  color: #2f6bff;
  font-weight: 600;
}

.reply-text {
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #3a4150;
  line-height: 1.6;
  word-break: break-all;
}

.ticket-time {
  margin-top: 16rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.loading,
.loaded-all {
  text-align: center;
  color: #9aa2af;
  font-size: 24rpx;
  padding: 20rpx 0;
}
</style>
