<script setup>
// 公告详情：富文本渲染（rich-text），供首页公告栏与 Banner 跳转
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { apiAnnouncementDetail } from '@/api/operation'

const notice = ref(null)
const loading = ref(true)

onLoad(async (query) => {
  try {
    notice.value = await apiAnnouncementDetail(query.id)
    if (notice.value && notice.value.title) {
      uni.setNavigationBarTitle({ title: notice.value.title })
    }
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
})

function fmtDate(ts) {
  return (ts || '').slice(0, 10)
}
</script>

<template>
  <view class="page">
    <view v-if="notice" class="card">
      <view class="title">{{ notice.title }}</view>
      <view class="time">{{ fmtDate(notice.createdAt) }}</view>
      <rich-text class="content" :nodes="notice.content || ''" />
    </view>
    <view v-if="!notice && !loading" class="empty">公告不存在或已下线</view>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx;
}

.card {
  background: #ffffff;
  border-radius: 12rpx;
  padding: 32rpx 28rpx;
}

.title {
  font-size: 34rpx;
  font-weight: 700;
  color: #26282c;
  line-height: 1.4;
}

.time {
  font-size: 24rpx;
  color: #a0a6b0;
  margin: 16rpx 0 24rpx;
}

.content {
  font-size: 28rpx;
  color: #3a3f4a;
  line-height: 1.7;
}

.empty {
  text-align: center;
  color: #a0a6b0;
  font-size: 26rpx;
  padding: 120rpx 0;
}
</style>
