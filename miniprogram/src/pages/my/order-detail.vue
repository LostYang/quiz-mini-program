<script setup>
// 订单详情：金额、支付时间、课程授权（FR-I10）；无退款入口，仅售后提示
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { apiOrderDetail } from '@/api/order'
import { fenToYuan } from '@/utils/format'

const orderId = ref(null)
const detail = ref(null)
const loading = ref(true)

onLoad((query) => {
  orderId.value = query.id
  load()
})

async function load() {
  loading.value = true
  try {
    detail.value = await apiOrderDetail(orderId.value)
  } catch (e) {
    // 失败已在请求层 toast（订单不存在等）
  } finally {
    loading.value = false
  }
}

function goCourse() {
  const order = detail.value && detail.value.order
  if (order) {
    uni.navigateTo({ url: '/pages/course/detail?id=' + order.courseId })
  }
}

// 售后工单入口（FR-I10/I13）：携带订单与课程便于客服定位
function goAfterSales() {
  const order = detail.value && detail.value.order
  const query = order ? `orderId=${order.id}&courseId=${order.courseId}` : ''
  uni.navigateTo({ url: '/pages/my/after-sales' + (query ? '?' + query : '') })
}

// 售后规则协议（后台可配置，FR-AC06）
function goAfterSalesRule() {
  uni.navigateTo({ url: '/pages/agreement/detail?type=AFTER_SALES' })
}
</script>

<template>
  <view class="page">
    <view v-if="loading" class="loading">加载中…</view>

    <template v-if="detail">
      <view class="card status-card" :class="{ paid: detail.order.status === 'PAID', pending: detail.order.status === 'PENDING' }">
        <view class="status-text">{{ detail.order.statusText || detail.order.status }}</view>
        <view class="status-amount">¥{{ fenToYuan(detail.order.amount) }}</view>
        <view v-if="detail.order.status === 'PENDING'" class="status-tip">
          待支付：可回到课程详情继续完成支付
        </view>
      </view>

      <view class="card">
        <view class="card-title">订单信息</view>
        <view class="info-row">
          <view class="info-label">订单编号</view>
          <view class="info-value">{{ detail.order.orderNo }}</view>
        </view>
        <view class="info-row">
          <view class="info-label">课程名称</view>
          <view class="info-value">{{ detail.order.courseName }}</view>
        </view>
        <view class="info-row">
          <view class="info-label">支付方式</view>
          <view class="info-value">{{ detail.order.channelText || detail.order.channel }}</view>
        </view>
        <view class="info-row">
          <view class="info-label">下单时间</view>
          <view class="info-value">{{ detail.order.createdAt }}</view>
        </view>
        <view v-if="detail.order.paidAt" class="info-row">
          <view class="info-label">支付时间</view>
          <view class="info-value">{{ detail.order.paidAt }}</view>
        </view>
      </view>

      <view class="card">
        <view class="card-title">课程授权</view>
        <view class="auth-line">
          <view class="auth-badge" :class="{ ok: detail.authorized }">
            {{ detail.authorized ? '已解锁' : '未解锁' }}
          </view>
          <view class="auth-desc">
            {{ detail.authorized ? '视频课时与题库已全部解锁，长期有效' : '完成支付后自动解锁全部视频与题库' }}
          </view>
        </view>
        <view class="go-course" @tap="goCourse">查看课程 ›</view>
      </view>

      <view class="card">
        <view class="card-title">支付记录</view>
        <view v-if="!detail.payments || !detail.payments.length" class="empty">暂无支付记录</view>
        <view v-for="pay in detail.payments" :key="pay.id" class="pay-row">
          <view class="pay-info">
            <view class="pay-txid">{{ pay.transactionId }}</view>
            <view class="pay-time">{{ pay.createdAt }}</view>
          </view>
          <view class="pay-amount">¥{{ fenToYuan(pay.amount) }}</view>
        </view>
      </view>

      <!-- 售后说明与工单入口（不支持退款，FR-I10/I13/I19） -->
      <view class="after-sales">
        <view class="after-sales-text">
          课程为虚拟内容服务，开通后不支持退款；如遇课程未解锁或无法学习，可提交售后工单处理。
          <text class="after-sales-link" @tap="goAfterSalesRule">查看《售后规则》›</text>
        </view>
        <view class="after-sales-btn" @tap="goAfterSales">提交售后工单 ›</view>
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

.loading {
  text-align: center;
  color: #7a8290;
  padding: 200rpx 0;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 30rpx;
  margin-bottom: 24rpx;
}

.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #26282c;
  margin-bottom: 20rpx;
}

.status-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 48rpx 30rpx;
}

.status-card.pending {
  background: linear-gradient(135deg, #ff7a45, #ffa06b);
}

.status-card.paid {
  background: linear-gradient(135deg, #17b26a, #5ecf97);
}

.status-card:not(.paid):not(.pending) {
  background: linear-gradient(135deg, #8a93a3, #b0b7c3);
}

.status-text {
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 700;
}

.status-amount {
  margin-top: 14rpx;
  color: #ffffff;
  font-size: 56rpx;
  font-weight: 700;
}

.status-tip {
  margin-top: 14rpx;
  color: rgba(255, 255, 255, 0.9);
  font-size: 24rpx;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 14rpx 0;
}

.info-label {
  font-size: 26rpx;
  color: #7a8290;
  flex-shrink: 0;
  margin-right: 24rpx;
}

.info-value {
  font-size: 26rpx;
  color: #26282c;
  text-align: right;
  word-break: break-all;
}

.auth-line {
  display: flex;
  align-items: center;
}

.auth-badge {
  font-size: 24rpx;
  padding: 6rpx 20rpx;
  border-radius: 999rpx;
  background: #f2f3f6;
  color: #7a8290;
  flex-shrink: 0;
}

.auth-badge.ok {
  background: #e6f8ef;
  color: #17b26a;
}

.auth-desc {
  margin-left: 20rpx;
  font-size: 24rpx;
  color: #7a8290;
}

.go-course {
  margin-top: 24rpx;
  text-align: center;
  color: #2f6bff;
  font-size: 28rpx;
  background: #e8efff;
  border-radius: 999rpx;
  padding: 16rpx 0;
}

.pay-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #f2f3f6;
}

.pay-row:last-child {
  border-bottom: none;
}

.pay-txid {
  font-size: 26rpx;
  color: #26282c;
  word-break: break-all;
}

.pay-time {
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #9aa2af;
}

.pay-amount {
  color: #ff5b2e;
  font-size: 28rpx;
  font-weight: 600;
  flex-shrink: 0;
  margin-left: 20rpx;
}

.empty {
  text-align: center;
  color: #9aa2af;
  font-size: 24rpx;
  padding: 20rpx 0;
}

.after-sales {
  text-align: center;
  padding: 10rpx 32rpx 20rpx;
}

.after-sales-text {
  font-size: 22rpx;
  color: #9aa2af;
  line-height: 1.8;
}

.after-sales-link {
  color: #2f6bff;
}

.after-sales-btn {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #2f6bff;
}
</style>
