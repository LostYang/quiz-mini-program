<script setup>
// 我的笔记（FR-J06/G09）：跨设备同步的题目笔记列表，可预览与删除
import { ref } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { apiNoteList, apiNoteRemove } from '@/api/note'
import { getToken } from '@/utils/auth'

const TYPE_NAMES = { JUDGE: '判断题', SINGLE: '单选题', MULTI: '多选题' }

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
    // 一次拉全量（学员笔记量级小），更新时间倒序
    const page = await apiNoteList({ pageNum: 1, pageSize: 999 })
    list.value = page.rows || []
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

function removeNote(n) {
  uni.showModal({
    title: '删除笔记',
    content: '确定删除该题笔记吗？删除后不可恢复。',
    confirmColor: '#e5484d',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await apiNoteRemove(n.questionId)
        uni.showToast({ title: '已删除', icon: 'none' })
        list.value = list.value.filter((x) => x.questionId !== n.questionId)
      } catch (e) {
        // 失败已在请求层 toast
      }
    }
  })
}

function goLogin() {
  uni.navigateTo({ url: '/pages/login/login' })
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
      <view class="empty-text">登录后可查看笔记</view>
      <button class="login-btn" @tap="goLogin">去登录</button>
    </view>

    <template v-else>
      <template v-if="list.length">
        <view class="count">共 {{ list.length }} 条笔记</view>
        <view v-for="n in list" :key="n.questionId" class="item">
          <view class="item-head">
            <view class="tag">{{ TYPE_NAMES[n.questionType] || '题目' }}</view>
            <view class="course">{{ n.courseName }}</view>
            <view class="del" @tap="removeNote(n)">删除</view>
          </view>
          <view class="stem">{{ n.stem }}</view>
          <view class="content">{{ n.content }}</view>
          <view class="time">更新于 {{ formatDate(n.updatedAt) }}</view>
        </view>
      </template>

      <!-- 空态 -->
      <view v-else-if="!loading" class="empty">
        <view class="empty-text">暂无笔记</view>
        <view class="empty-tip">做题时点击题目卡上的「笔记」即可记录</view>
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
  flex-shrink: 0;
}

.course {
  margin-left: 16rpx;
  font-size: 22rpx;
  color: #5a6070;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.del {
  margin-left: auto;
  flex-shrink: 0;
  color: #e5484d;
  font-size: 22rpx;
  padding: 4rpx 12rpx;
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
  background: #e8efff;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  font-size: 24rpx;
  color: #3d4148;
  line-height: 1.6;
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
