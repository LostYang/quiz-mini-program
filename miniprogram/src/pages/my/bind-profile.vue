<script setup>
// 身份信息绑定页（FR-A10）：微信登录成功后引导绑定手机号与身份证号，可跳过；
// 手机号走 getPhoneNumber 授权 code 由后端换取；身份证手动输入由后端做校验位校验
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { apiBindIdCard, apiBindPhone, apiUserProfile } from '@/api/user'
import { updateUser } from '@/store/user'

const profile = ref(null)
const idCard = ref('')
const loading = ref(true)
const binding = ref(false)
const submitting = ref(false)
// 已绑身份证的重新填写模式（后端允许覆盖修正，输错场景）
const editing = ref(false)

onLoad(() => {
  load()
})

async function load() {
  loading.value = true
  try {
    const vo = await apiUserProfile()
    profile.value = vo
    syncNeedProfile(vo)
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

// 身份证脱敏展示：前 6 后 4
const idCardMasked = computed(() => {
  const c = profile.value && profile.value.idCard
  if (!c || c.length < 10) return c || ''
  return c.slice(0, 6) + '********' + c.slice(-4)
})

// 两项是否已绑齐（决定完成按钮态）
const allBound = computed(() => {
  return !!(profile.value && profile.value.phone && profile.value.idCard)
})

// 同步本地登录态的补绑标记（「我的」页横幅随之显隐）
function syncNeedProfile(vo) {
  updateUser({ needProfile: !vo.phone || !vo.idCard })
}

// 进入身份证重新填写模式（清空输入，聚焦新号码）
function startEditIdCard() {
  editing.value = true
  idCard.value = ''
}

// 绑定手机号（getPhoneNumber 授权 code 由后端换取真实号码）
function onGetPhone(e) {
  if (binding.value) return
  if (!e.detail || !e.detail.code) {
    // 用户拒绝授权或基础库过低（无 code），不视为错误
    return
  }
  binding.value = true
  apiBindPhone(e.detail.code)
    .then((phone) => {
      profile.value = Object.assign({}, profile.value, { phone })
      syncNeedProfile(profile.value)
      uni.showToast({ title: '手机号绑定成功', icon: 'success' })
    })
    .catch(() => {})
    .finally(() => {
      binding.value = false
    })
}

// 提交身份证：本地先做 18 位格式校验，校验位由后端校验
async function submitIdCard() {
  const card = (idCard.value || '').trim().toUpperCase()
  if (!/^\d{17}[\dX]$/.test(card)) {
    uni.showToast({ title: '请输入 18 位身份证号', icon: 'none' })
    return
  }
  if (submitting.value) return
  submitting.value = true
  try {
    const bound = await apiBindIdCard({ idCard: card })
    profile.value = Object.assign({}, profile.value, { idCard: bound })
    syncNeedProfile(profile.value)
    editing.value = false
    idCard.value = ''
    uni.showToast({ title: '身份证绑定成功', icon: 'success' })
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    submitting.value = false
  }
}

// 完成：绑齐返回；未绑齐允许暂跳（下次登录继续提示）
function done() {
  if (allBound.value) {
    uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/index/index' }) })
    return
  }
  uni.showModal({
    title: '暂不绑定',
    content: '身份证号与手机号用于机构实名核验，可稍后在「我的-编辑资料」中绑定',
    confirmText: '暂不绑定',
    cancelText: '继续绑定',
    success: (res) => {
      if (res.confirm) {
        uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/index/index' }) })
      }
    }
  })
}
</script>

<template>
  <view class="page">
    <view class="intro">
      <view class="intro-title">绑定身份信息</view>
      <view class="intro-desc">身份证号与手机号用于机构实名核验与账号找回，请尽快完成绑定</view>
    </view>

    <!-- 手机号 -->
    <view class="row">
      <view class="label">手机号</view>
      <view v-if="profile && profile.phone" class="bound-box">
        <view class="bound-value">{{ profile.phone.slice(0, 3) + '****' + profile.phone.slice(-4) }}</view>
        <button class="rebind-btn" open-type="getPhoneNumber" @getphonenumber="onGetPhone">
          {{ binding ? '绑定中…' : '更换' }}
        </button>
      </view>
      <button v-else class="bind-btn" open-type="getPhoneNumber" @getphonenumber="onGetPhone">
        {{ binding ? '绑定中…' : '微信授权绑定' }}
      </button>
    </view>
    <view class="tip">通过微信手机号授权一键绑定，不手动输入</view>

    <!-- 身份证号：未绑或重新填写时展示输入分支，已绑展示脱敏值（后端允许覆盖修正） -->
    <template v-if="profile && profile.idCard && !editing">
      <view class="row">
        <view class="label">身份证号</view>
        <view class="bound-box">
          <view class="bound-value">{{ idCardMasked }}</view>
          <view class="rebind-btn" @tap="startEditIdCard">重新填写</view>
        </view>
      </view>
      <view class="tip">已绑定；如信息有误可重新填写修正（将按校验位规则校验）</view>
    </template>
    <template v-else>
      <view class="row column">
        <view class="label">身份证号</view>
        <input
          v-model="idCard"
          class="idcard-input"
          type="idcard"
          placeholder="请输入 18 位身份证号"
          :maxlength="18"
        />
        <button class="bind-btn submit" :class="{ busy: submitting }" :disabled="submitting" @tap="submitIdCard">
          {{ submitting ? '校验中…' : '校验并绑定' }}
        </button>
      </view>
      <view class="tip">将按国家标准校验位规则校验，仅用于机构实名核验</view>
    </template>

    <!-- 完成 / 暂跳 -->
    <button class="done-btn" @tap="done">{{ allBound ? '完成' : '暂不绑定，稍后再说' }}</button>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx;
}

.intro {
  padding: 30rpx 12rpx 26rpx;
}

.intro-title {
  font-size: 38rpx;
  font-weight: 700;
  color: #26282c;
}

.intro-desc {
  font-size: 24rpx;
  color: #7a8290;
  margin-top: 12rpx;
  line-height: 1.6;
}

.row {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 26rpx 24rpx;
  margin-bottom: 16rpx;
}

.row.column {
  flex-wrap: wrap;
}

.label {
  width: 150rpx;
  font-size: 28rpx;
  color: #26282c;
  font-weight: 600;
  flex-shrink: 0;
}

.bound-box {
  flex: 1;
  display: flex;
  align-items: center;
}

.bound-value {
  font-size: 28rpx;
  color: #26282c;
  letter-spacing: 1rpx;
}

.idcard-input {
  width: 100%;
  margin-top: 20rpx;
  font-size: 30rpx;
  letter-spacing: 2rpx;
  background: #f5f6f8;
  border-radius: 12rpx;
  padding: 20rpx 24rpx;
  box-sizing: border-box;
}

.bind-btn {
  margin-left: auto;
  font-size: 26rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  padding: 8rpx 30rpx;
  line-height: 1.6;
}

.bind-btn.submit {
  width: 100%;
  margin: 24rpx 0 0;
  font-size: 30rpx;
  padding: 18rpx 0;
}

.bind-btn::after {
  border: none;
}

.bind-btn.busy {
  opacity: 0.6;
}

.rebind-btn {
  margin-left: auto;
  font-size: 26rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  padding: 8rpx 30rpx;
  line-height: 1.6;
}

.rebind-btn::after {
  border: none;
}

.tip {
  font-size: 22rpx;
  color: #a0a6b0;
  padding: 0 12rpx 20rpx;
}

.done-btn {
  margin-top: 40rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  border-radius: 999rpx;
}

.done-btn.busy {
  opacity: 0.6;
}
</style>
