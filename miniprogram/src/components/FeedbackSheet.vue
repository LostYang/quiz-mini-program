<script setup>
// 题目纠错弹层（FR-C11/FR-F12）：纠错类型单选 + 问题描述 + 提交
// 练习页与考试报告页复用；提交成功后关闭并通知父组件
import { ref, watch } from 'vue'
import { apiFeedbackSubmit } from '@/api/feedback'

const props = defineProps({
  show: { type: Boolean, default: false },
  questionId: { type: [Number, String], default: null },
  stem: { type: String, default: '' }
})
const emit = defineEmits(['close', 'submitted'])

// 纠错类型（与后端 question_feedback.type 枚举对齐）
const TYPE_OPTIONS = [
  { value: 'ANSWER', label: '答案错误' },
  { value: 'ANALYSIS', label: '解析错误' },
  { value: 'TYPO', label: '错别字' },
  { value: 'IMAGE', label: '图片问题' },
  { value: 'OTHER', label: '其他' }
]

const type = ref('ANSWER')
const content = ref('')
const busy = ref(false)

// 每次打开重置草稿
watch(
  () => props.show,
  (v) => {
    if (v) {
      type.value = 'ANSWER'
      content.value = ''
      busy.value = false
    }
  }
)

function close() {
  if (busy.value) return
  emit('close')
}

async function submit() {
  if (busy.value || !props.questionId) return
  if (!type.value) {
    uni.showToast({ title: '请选择纠错类型', icon: 'none' })
    return
  }
  const text = content.value.trim()
  if (!text) {
    uni.showToast({ title: '请填写问题描述', icon: 'none' })
    return
  }
  busy.value = true
  try {
    await apiFeedbackSubmit({
      questionId: props.questionId,
      type: type.value,
      content: text
    })
    uni.showToast({ title: '已提交，感谢反馈', icon: 'none' })
    emit('submitted')
    emit('close')
  } catch (e) {
    // 失败已在请求层 toast（重复提交/限流提示由后端返回）
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <view v-if="show" class="mask" @tap="close">
    <view class="sheet" @tap.stop>
      <view class="sheet-title">题目纠错</view>
      <view v-if="stem" class="stem">「{{ stem }}」</view>

      <view class="label">纠错类型</view>
      <view class="types">
        <view
          v-for="t in TYPE_OPTIONS"
          :key="t.value"
          class="type-chip"
          :class="{ active: type === t.value }"
          @tap="type = t.value"
        >{{ t.label }}</view>
      </view>

      <view class="label">问题描述</view>
      <textarea
        v-model="content"
        class="content-input"
        :maxlength="1000"
        placeholder="请描述具体问题，例如：正确答案应为…"
      />
      <view class="count">{{ content.length }}/1000</view>

      <view class="submit-btn" :class="{ disabled: busy }" @tap="submit">
        {{ busy ? '提交中…' : '提交' }}
      </view>
    </view>
  </view>
</template>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 20;
  display: flex;
  align-items: flex-end;
}

.sheet {
  width: 100%;
  background: #ffffff;
  border-radius: 32rpx 32rpx 0 0;
  padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
  max-height: 85vh;
  overflow-y: auto;
}

.sheet-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #26282c;
}

.stem {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #7a8290;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}

.label {
  margin-top: 30rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #3d4148;
}

.types {
  margin-top: 16rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.type-chip {
  padding: 10rpx 28rpx;
  background: #f2f3f6;
  border: 2rpx solid #f2f3f6;
  border-radius: 999rpx;
  font-size: 26rpx;
  color: #5a6070;
}

.type-chip.active {
  background: #e8efff;
  border-color: #2f6bff;
  color: #2f6bff;
}

.content-input {
  margin-top: 16rpx;
  width: 100%;
  height: 200rpx;
  background: #f8f9fb;
  border-radius: 14rpx;
  padding: 20rpx;
  font-size: 26rpx;
  color: #26282c;
  box-sizing: border-box;
}

.count {
  margin-top: 8rpx;
  text-align: right;
  font-size: 22rpx;
  color: #a0a6b0;
}

.submit-btn {
  margin-top: 30rpx;
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 20rpx 0;
}

.submit-btn.disabled {
  background: #c3c8d1;
}
</style>
