<template>
  <div class="url-image-upload">
    <div v-for="(url, i) in modelValue" :key="url + i" class="img-item" :style="sizeStyle">
      <el-image :src="url" fit="cover" :preview-src-list="modelValue" :initial-index="i" preview-teleported hide-on-click-modal />
      <el-icon class="img-remove" @click.stop="removeAt(i)"><CircleClose /></el-icon>
    </div>
    <el-upload
      v-if="modelValue.length < limit"
      :show-file-list="false"
      :action="uploadUrl"
      :headers="headers"
      :accept="accept"
      :on-success="onSuccess"
      :on-error="onError"
      :before-upload="beforeUpload"
    >
      <div class="img-add" :style="sizeStyle">
        <el-icon><Plus /></el-icon>
      </div>
    </el-upload>
  </div>
</template>

<script setup lang="ts">
import { globalHeaders } from '@/utils/request';

/**
 * URL 图片上传（modelValue 为图片 URL 数组，区别于 ossId 语义的 ImageUpload）
 * 用于题干/选项/解析等以 URL 数组存储图片的场景（FR-C08）。
 */
const props = withDefaults(
  defineProps<{
    modelValue: string[];
    limit?: number;
    fileSize?: number;
    size?: number;
  }>(),
  { limit: 6, fileSize: 5, size: 78 }
);

const emit = defineEmits(['update:modelValue']);

const accept = '.png,.jpg,.jpeg';
const uploadUrl = import.meta.env.VITE_APP_BASE_API + '/resource/oss/upload';
const headers = globalHeaders();
const sizeStyle = computed(() => ({ width: `${props.size}px`, height: `${props.size}px` }));

const removeAt = (index: number) => {
  const list = [...props.modelValue];
  list.splice(index, 1);
  emit('update:modelValue', list);
};

const beforeUpload = (file: File) => {
  if (!file.type.startsWith('image/')) {
    ElMessage.error('仅支持上传图片文件');
    return false;
  }
  if (file.size / 1024 / 1024 > props.fileSize) {
    ElMessage.error(`图片大小不能超过 ${props.fileSize}MB`);
    return false;
  }
  return true;
};

const onSuccess = (res: any) => {
  if (res.code === 200 && res.data?.url) {
    emit('update:modelValue', [...props.modelValue, res.data.url]);
  } else {
    ElMessage.error(res.msg || '图片上传失败');
  }
};

const onError = () => {
  ElMessage.error('图片上传失败');
};
</script>

<style lang="scss" scoped>
.url-image-upload {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  width: 100%;

  .img-item {
    position: relative;
    border-radius: 6px;
    overflow: visible;

    .el-image {
      width: 100%;
      height: 100%;
      border-radius: 6px;
      border: 1px solid var(--el-border-color-lighter);
    }

    .img-remove {
      position: absolute;
      top: -6px;
      right: -6px;
      width: 16px;
      height: 16px;
      font-size: 16px;
      color: var(--el-text-color-secondary);
      background: var(--el-bg-color);
      border-radius: 50%;
      cursor: pointer;

      &:hover {
        color: var(--el-color-danger);
      }
    }
  }

  .img-add {
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px dashed var(--el-border-color);
    border-radius: 6px;
    color: var(--el-text-color-secondary);
    cursor: pointer;
    transition: border-color 0.2s;

    &:hover {
      border-color: var(--el-color-primary);
      color: var(--el-color-primary);
    }
  }
}
</style>
