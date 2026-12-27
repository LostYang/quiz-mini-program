<script setup>
// 题目笔记弹层（FR-G08）：打开时自动加载已有笔记回显，支持保存与删除
// 练习页与考试报告页复用；保存/删除后通知父组件更新题目笔记标记
import { ref, watch } from 'vue'
import { apiNoteRemove, apiNoteSave, apiNoteStatus } from '@/api/note'

const props = defineProps({
  show: { type: Boolean, default: false },
  questionId: { type: [Number, String], default: null },
  stem: { type: String, default: '' }
})
const emit = defineEmits(['close', 'saved', 'removed'])

const content = ref('')
const busy = ref(false)
// 是否已有笔记（决定删除按钮显隐）
const existed = ref(false)

// 打开时重置并加载已有笔记
watch(
  () => props.show,
  async (v) => {
    if (!v) return
    content.value = ''
    existed.value = false
    busy.value = false
    if (!props.questionId) return
    try {
      const notes = await apiNoteStatus([Number(props.questionId)])
      if (notes && notes.length) {
        content.value = notes[0].content || ''
        existed.value = true
      }
    } catch (e) {
      // 加载失败按新建处理，保存时会覆盖
    }
  }
)

function close() {
  if (busy.value) return
  emit('close')
}

async function save() {
  if (busy.value || !props.questionId) return
  const text = content.value.trim()
  if (!text) {
    uni.showToast({ title: '笔记内容不能为空', icon: 'none' })
    return
  }
  busy.value = true
  try {
    await apiNoteSave({
      questionId: Number(props.questionId),
      content: text
    })
    uni.showToast({ title: '已保存', icon: 'none' })
    emit('saved', text)
    emit('close')
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    busy.value = false
  }
}

async function remove() {
  if (busy.value || !props.questionId) return
  busy.value = true
  try {
    await apiNoteRemove(Number(props.questionId))
    uni.showToast({ title: '已删除', icon: 'none' })
    emit('removed')
    emit('close')
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <view v-if="show" class="mask" @tap="close">
    <view class="sheet" @tap.stop>
      <view class="sheet-title">我的笔记</view>
      <view v-if="stem" class="stem">「{{ stem }}」</view>

      <textarea
        v-model="content"
        class="content-input"
        :maxlength="2000"
        :placeholder="existed ? '编辑笔记…' : '记录解题思路、易错点、关联知识点…'"
      />
      <view class="count">{{ content.length }}/2000</view>

      <view class="btn-row">
        <view v-if="existed" class="remove-btn" :class="{ disabled: busy }" @tap="remove">删除</view>
        <view class="save-btn" :class="{ disabled: busy }" @tap="save">
          {{ busy ? '处理中…' : '保存' }}
        </view>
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

.content-input {
  margin-top: 24rpx;
  width: 100%;
  height: 260rpx;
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

.btn-row {
  margin-top: 30rpx;
  display: flex;
  gap: 20rpx;
}

.save-btn {
  flex: 1;
  text-align: center;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border-radius: 999rpx;
  padding: 20rpx 0;
}

.remove-btn {
  text-align: center;
  background: #fff1f0;
  color: #e5484d;
  font-size: 30rpx;
  border-radius: 999rpx;
  padding: 20rpx 48rpx;
}

.save-btn.disabled,
.remove-btn.disabled {
  opacity: 0.5;
}
</style>
