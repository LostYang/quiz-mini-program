<script setup>
// 我的订单：状态/金额/渠道/时间（FR-I09），点击进入订单详情（FR-I10）
import { ref } from 'vue'
import { onShow, onReachBottom } from '@dcloudio/uni-app'
import { isLoggedIn } from '@/store/user'
import { apiOrderList } from '@/api/order'
import { fenToYuan } from '@/utils/format'

const PAGE_SIZE = 10

const logged = ref(false)
const loading = ref(false)
const orders = ref([])
const total = ref(0)
const pageNum = ref(1)
const finished = ref(false)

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
  orders.value = []
  finished.value = false
  load()
}

async function load() {
  if (loading.value || finished.value) {
    return
  }
  loading.value = true
  try {
    const data = await apiOrderList({ pageNum: pageNum.value, pageSize: PAGE_SIZE })
    const rows = (data && data.rows) || []
    orders.value = orders.value.concat(rows)
    total.value = (data && data.total) || 0
    if (orders.value.length >= total.value || rows.length < PAGE_SIZE) {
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

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function goDetail(order) {
  uni.navigateTo({ url: '/pages/my/order-detail?id=' + order.id })
}

// 状态徽标配色：已支付绿 / 待支付橙 / 其余灰
function statusClass(status) {
  if (status === 'PAID') {
    return 'paid'
  }
  if (status === 'PENDING') {
    return 'pending'
  }
  return 'closed'
}
</script>

<template>
  <view class="page">
    <!-- 未登录引导 -->
    <view v-if="!logged" class="login-guide" @tap="goLogin">
      <view class="guide-icon">🧾</view>
      <view class="guide-text">登录后查看你的订单</view>
      <view class="guide-btn">去登录</view>
    </view>

    <template v-else>
      <view v-if="!loading && !orders.length" class="empty">
        暂无订单，去首页选一门课程开通吧
      </view>

      <view v-for="order in orders" :key="order.id" class="order-card" @tap="goDetail(order)">
        <view class="order-head">
          <view class="order-no">{{ order.orderNo }}</view>
          <view class="order-status" :class="statusClass(order.status)">{{ order.statusText || order.status }}</view>
        </view>
        <view class="order-body">
          <view class="order-course">{{ order.courseName }}</view>
          <view class="order-meta">
            <text>{{ order.channelText || order.channel }}</text>
            <text>{{ order.createdAt }}</text>
          </view>
        </view>
        <view class="order-foot">
          <view class="order-amount">¥{{ fenToYuan(order.amount) }}</view>
          <view class="order-go">详情 ›</view>
        </view>
      </view>

      <view v-if="loading" class="loading">加载中…</view>
      <view v-else-if="orders.length && finished" class="loaded-all">共 {{ total }} 笔订单</view>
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

.order-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
}

.order-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 18rpx;
  border-bottom: 1rpx solid #f2f3f6;
}

.order-no {
  font-size: 24rpx;
  color: #9aa2af;
}

.order-status {
  font-size: 24rpx;
  font-weight: 600;
}

.order-status.paid {
  color: #17b26a;
}

.order-status.pending {
  color: #ff7a45;
}

.order-status.closed {
  color: #9aa2af;
}

.order-body {
  padding: 20rpx 0;
}

.order-course {
  font-size: 28rpx;
  font-weight: 600;
  color: #26282c;
}

.order-meta {
  display: flex;
  gap: 24rpx;
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.order-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order-amount {
  color: #ff5b2e;
  font-size: 32rpx;
  font-weight: 700;
}

.order-go {
  color: #2f6bff;
  font-size: 24rpx;
}

.loading,
.loaded-all {
  text-align: center;
  color: #9aa2af;
  font-size: 24rpx;
  padding: 20rpx 0;
}
</style>
