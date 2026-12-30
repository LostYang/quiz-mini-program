<script setup>
// 资料编辑（FR-J01 头像/昵称 + FR-A02 手机号绑定）：
// 头像走微信 chooseAvatar 授权 -> 上传 MinIO 公开桶；昵称支持微信昵称快捷填入；
// 手机号走 getPhoneNumber 授权 code 由后端换取，可跳过
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { apiBindPhone, apiUpdateProfile, apiUploadAvatar, apiUserProfile } from '@/api/user'
import { updateUser } from '@/store/user'
import { resolveUrl } from '@/utils/request'

const profile = ref(null)
const nickname = ref('')
// 头像本地预览路径（chooseAvatar 返回临时文件，保存时才上传）
const avatarLocal = ref('')
// 是否更换了头像（决定保存时是否上传）
const avatarChanged = ref(false)
const loading = ref(true)
const saving = ref(false)
const binding = ref(false)

onLoad(() => {
  load()
})

async function load() {
  loading.value = true
  try {
    const vo = await apiUserProfile()
    profile.value = vo
    nickname.value = vo.nickname || ''
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    loading.value = false
  }
}

// 头像展示地址：已更换用本地预览，否则用服务器头像（相对路径拼 BASE_URL）
const avatarShown = computed(() => {
  if (avatarLocal.value) return avatarLocal.value
  return profile.value && profile.value.avatar ? resolveUrl(profile.value.avatar) : ''
})

// 手机号脱敏展示：138****1234
const phoneMasked = computed(() => {
  const p = profile.value && profile.value.phone
  if (!p || p.length < 7) return p || ''
  return p.slice(0, 3) + '****' + p.slice(-4)
})

// 身份证脱敏展示：前 6 后 4
const idCardMasked = computed(() => {
  const c = profile.value && profile.value.idCard
  if (!c || c.length < 10) return c || ''
  return c.slice(0, 6) + '********' + c.slice(-4)
})

// 身份证绑定/修改跳转绑定页（FR-A10）
function goBindProfile() {
  uni.navigateTo({ url: '/pages/my/bind-profile' })
}

// 微信头像授权（open-type=chooseAvatar）：返回临时文件路径仅当次会话有效
function onChooseAvatar(e) {
  if (e.detail && e.detail.avatarUrl) {
    avatarLocal.value = e.detail.avatarUrl
    avatarChanged.value = true
  }
}

// 保存资料：先上传新头像（若有），再提交昵称与头像 URL
async function save() {
  const name = (nickname.value || '').trim()
  if (!name) {
    uni.showToast({ title: '请填写昵称', icon: 'none' })
    return
  }
  if (name.length > 30) {
    uni.showToast({ title: '昵称不能超过 30 字', icon: 'none' })
    return
  }
  if (saving.value) return
  saving.value = true
  try {
    let avatarUrl
    if (avatarChanged.value) {
      avatarUrl = await apiUploadAvatar(avatarLocal.value)
    }
    const data = await apiUpdateProfile({ nickname: name, avatar: avatarUrl })
    // 同步本地学员资料（「我的」页头像昵称即时刷新）
    updateUser({ nickname: data.nickname, avatar: data.avatar })
    profile.value = data
    avatarLocal.value = ''
    avatarChanged.value = false
    uni.showToast({ title: '已保存', icon: 'success' })
    setTimeout(() => uni.navigateBack(), 600)
  } catch (e) {
    // 失败已在请求层 toast
  } finally {
    saving.value = false
  }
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
      uni.showToast({ title: '绑定成功', icon: 'success' })
    })
    .catch(() => {})
    .finally(() => {
      binding.value = false
    })
}
</script>

<template>
  <view class="page">
    <!-- 头像 -->
    <view class="row">
      <view class="label">头像</view>
      <button class="avatar-btn" open-type="chooseAvatar" @chooseavatar="onChooseAvatar">
        <image v-if="avatarShown" class="avatar-img" :src="avatarShown" mode="aspectFill" />
        <view v-else class="avatar-holder">学</view>
        <view class="arrow">›</view>
      </button>
    </view>

    <!-- 昵称 -->
    <view class="row">
      <view class="label">昵称</view>
      <input
        v-model="nickname"
        class="nickname-input"
        type="nickname"
        placeholder="填写昵称（支持微信昵称快捷填入）"
        :maxlength="30"
      />
    </view>

    <!-- 手机号（FR-A02：可跳过，用于机构核验、账号找回与客服） -->
    <view class="row">
      <view class="label">手机号</view>
      <view v-if="profile && profile.phone" class="phone-box">
        <view class="phone">{{ phoneMasked }}</view>
        <button class="rebind-btn" open-type="getPhoneNumber" @getphonenumber="onGetPhone">
          {{ binding ? '绑定中…' : '更换' }}
        </button>
      </view>
      <button v-else class="phone-btn" open-type="getPhoneNumber" @getphonenumber="onGetPhone">
        {{ binding ? '绑定中…' : '绑定（可跳过）' }}
      </button>
    </view>
    <view class="tip">手机号仅用于机构核验、账号找回与客服联系，可选择不绑定</view>

    <!-- 身份证号（FR-A10：与手机号同页管理，绑定/修改跳转绑定页） -->
    <view class="row">
      <view class="label">身份证号</view>
      <view v-if="profile && profile.idCard" class="phone-box">
        <view class="phone">{{ idCardMasked }}</view>
        <view class="rebind-btn" @tap="goBindProfile">修改</view>
      </view>
      <view v-else class="phone-btn" @tap="goBindProfile">去绑定</view>
    </view>
    <view class="tip">身份证号仅用于机构实名核验，校验位校验后落库</view>

    <!-- 保存 -->
    <button class="save-btn" :class="{ busy: saving }" :disabled="saving" @tap="save">
      {{ saving ? '保存中…' : '保存' }}
    </button>
  </view>
</template>

<style scoped>
.page {
  padding: 24rpx;
}

.row {
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 16rpx;
  padding: 26rpx 24rpx;
  margin-bottom: 20rpx;
}

.label {
  width: 130rpx;
  font-size: 28rpx;
  color: #26282c;
  font-weight: 600;
  flex-shrink: 0;
}

.avatar-btn {
  display: flex;
  align-items: center;
  flex: 1;
  margin: 0;
  padding: 0;
  background: transparent;
  line-height: inherit;
  font-size: inherit;
}

.avatar-btn::after {
  border: none;
}

.avatar-img {
  width: 108rpx;
  height: 108rpx;
  border-radius: 50%;
  background: #f2f3f6;
}

.avatar-holder {
  width: 108rpx;
  height: 108rpx;
  border-radius: 50%;
  background: #2f6bff;
  color: #ffffff;
  font-size: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.arrow {
  margin-left: auto;
  color: #c0c4cc;
  font-size: 32rpx;
}

.nickname-input {
  flex: 1;
  font-size: 28rpx;
}

.phone-box {
  flex: 1;
  display: flex;
  align-items: center;
}

.phone {
  font-size: 28rpx;
  color: #26282c;
}

.phone-btn,
.rebind-btn {
  margin-left: auto;
  font-size: 26rpx;
  color: #2f6bff;
  background: #e8efff;
  border-radius: 999rpx;
  padding: 8rpx 30rpx;
  line-height: 1.6;
}

.phone-btn {
  flex: 1;
  margin-left: 0;
}

.phone-btn::after,
.rebind-btn::after {
  border: none;
}

.tip {
  font-size: 22rpx;
  color: #a0a6b0;
  padding: 0 12rpx;
}

.save-btn {
  margin-top: 50rpx;
  background: #2f6bff;
  color: #ffffff;
  font-size: 30rpx;
  border-radius: 999rpx;
}

.save-btn.busy {
  opacity: 0.6;
}
</style>
