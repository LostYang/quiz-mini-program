<template>
  <view class="service-page">
    <view v-if="service" class="service-card">
      <view class="service-title">联系客服</view>
      <view v-if="service.workTime" class="service-work-time">服务时间：{{ service.workTime }}</view>

      <view v-if="service.phone" class="service-item" @click="callPhone">
        <view class="item-left">
          <text class="item-icon phone">☏</text>
          <view class="item-text">
            <view class="item-label">客服电话</view>
            <view class="item-value">{{ service.phone }}</view>
          </view>
        </view>
        <text class="item-action">拨打</text>
      </view>

      <view v-if="service.wechatId" class="service-item" @click="copyWechat">
        <view class="item-left">
          <text class="item-icon wechat">微</text>
          <view class="item-text">
            <view class="item-label">客服微信号</view>
            <view class="item-value">{{ service.wechatId }}</view>
          </view>
        </view>
        <text class="item-action">复制</text>
      </view>

      <view v-if="service.qrCode" class="qr-box">
        <image class="qr-image" :src="service.qrCode" mode="aspectFit" @click="previewQrCode"></image>
        <view class="qr-tip">长按或截图识别二维码，添加客服微信</view>
      </view>

      <button class="contact-btn" open-type="contact">在线客服（微信客服）</button>
    </view>

    <view v-else-if="!loading" class="service-empty">
      <text>客服信息暂未配置</text>
      <button class="contact-btn" open-type="contact">在线客服（微信客服）</button>
    </view>

    <view class="after-sales-entry" @click="goAfterSalesRule">
      <text>查看《售后规则》</text>
      <text class="entry-arrow">›</text>
    </view>
  </view>
</template>

<script setup>
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { apiCustomerService } from '@/api/operation'

const loading = ref(true)
const service = ref(null)

onShow(() => {
  loading.value = true
  apiCustomerService()
    .then((data) => {
      service.value = data || null
    })
    .catch(() => {
      service.value = null
    })
    .finally(() => {
      loading.value = false
    })
})

const callPhone = () => {
  if (!service.value?.phone) return
  uni.makePhoneCall({ phoneNumber: service.value.phone })
}

const copyWechat = () => {
  if (!service.value?.wechatId) return
  uni.setClipboardData({
    data: service.value.wechatId,
    success: () => {
      uni.showToast({ title: '已复制微信号', icon: 'success' })
    }
  })
}

const previewQrCode = () => {
  if (!service.value?.qrCode) return
  uni.previewImage({ urls: [service.value.qrCode] })
}

const goAfterSalesRule = () => {
  uni.navigateTo({ url: '/pages/agreement/detail?type=AFTER_SALES' })
}
</script>

<style lang="scss" scoped>
.service-page {
  padding: 24rpx;
  min-height: 100vh;
  background: #f5f6fa;

  .service-card {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 32rpx;
  }

  .service-title {
    font-size: 34rpx;
    font-weight: bold;
    color: #262626;
  }

  .service-work-time {
    margin-top: 10rpx;
    font-size: 24rpx;
    color: #999999;
  }

  .service-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 28rpx 0 8rpx;
    border-bottom: 1rpx solid #f0f0f0;

    .item-left {
      display: flex;
      align-items: center;
    }

    .item-icon {
      width: 72rpx;
      height: 72rpx;
      line-height: 72rpx;
      text-align: center;
      border-radius: 36rpx;
      margin-right: 20rpx;
      color: #ffffff;
      font-size: 34rpx;

      &.phone {
        background: #2979ff;
      }

      &.wechat {
        background: #07c160;
        font-size: 30rpx;
      }
    }

    .item-label {
      font-size: 24rpx;
      color: #999999;
    }

    .item-value {
      margin-top: 4rpx;
      font-size: 30rpx;
      color: #262626;
      font-weight: 500;
    }

    .item-action {
      font-size: 26rpx;
      color: #2979ff;
    }
  }

  .qr-box {
    padding-top: 28rpx;
    text-align: center;

    .qr-image {
      width: 320rpx;
      height: 320rpx;
    }

    .qr-tip {
      margin-top: 12rpx;
      font-size: 24rpx;
      color: #999999;
    }
  }

  .contact-btn {
    margin-top: 32rpx;
    background: #ff9f0a;
    color: #ffffff;
    font-size: 30rpx;
    border-radius: 44rpx;
    line-height: 88rpx;

    &::after {
      border: none;
    }
  }

  .service-empty {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 48rpx 32rpx;
    text-align: center;
    font-size: 26rpx;
    color: #999999;

    .contact-btn {
      margin-top: 24rpx;
    }
  }

  .after-sales-entry {
    margin-top: 24rpx;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 28rpx 32rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 28rpx;
    color: #333333;

    .entry-arrow {
      color: #cccccc;
      font-size: 32rpx;
    }
  }
}
</style>
