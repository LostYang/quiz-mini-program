import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { ChapterForm, ChapterVO, TaskForm, TaskVO, VideoForm, VideoQuery, VideoVO } from './types';

// ---------- 视频章节 ----------

export function listChapter(courseId: string | number): AxiosPromise<ChapterVO[]> {
  return request({ url: '/quiz/video/chapter/list', method: 'get', params: { courseId } });
}

export function addChapter(data: ChapterForm) {
  return request({ url: '/quiz/video/chapter', method: 'post', data });
}

export function updateChapter(data: ChapterForm) {
  return request({ url: '/quiz/video/chapter', method: 'put', data });
}

export function delChapter(id: string | number) {
  return request({ url: `/quiz/video/chapter/${id}`, method: 'delete' });
}

// ---------- 章节任务点（FR-V10/V11） ----------

// 查询章节任务点列表
export function listTask(chapterId: string | number): AxiosPromise<TaskVO[]> {
  return request({ url: '/quiz/video/task/list', method: 'get', params: { chapterId } });
}

// 保存章节任务点（整章覆盖）
export function saveTask(chapterId: string | number, data: TaskForm[]) {
  return request({ url: `/quiz/video/task/${chapterId}`, method: 'put', data });
}

// ---------- 课时 ----------

export function listVideo(query: VideoQuery): AxiosPromise<PageResult<VideoVO>> {
  return request({ url: '/quiz/video/list', method: 'get', params: query });
}

export function addVideo(data: VideoForm) {
  return request({ url: '/quiz/video', method: 'post', data });
}

export function updateVideo(data: VideoForm) {
  return request({ url: '/quiz/video', method: 'put', data });
}

export function delVideos(ids: string | number) {
  return request({ url: `/quiz/video/remove/${ids}`, method: 'delete' });
}

export function changeVideoStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({ url: `/quiz/video/${id}/status/${status}`, method: 'put' });
}

export function changeVideoTrial(id: string | number, flag: 0 | 1) {
  return request({ url: `/quiz/video/${id}/trial/${flag}`, method: 'put' });
}

/**
 * 管理端预览播放地址（外链直出，MinIO 私有桶返回短时签名 URL）
 */
export function getVideoPreviewUrl(id: string | number): AxiosPromise<string> {
  return request({ url: `/quiz/video/${id}/preview-url`, method: 'get' });
}

/**
 * 重试转码（FR-AV13）：失败课时不需重传视频，重新入队转码
 */
export function retryTranscode(id: string | number) {
  return request({ url: `/quiz/video/${id}/transcode/retry`, method: 'post' });
}

/**
 * 上传视频到 MinIO 私有桶，返回 objectKey（写入课时 fileUrl）
 */
export function uploadVideo(file: File): AxiosPromise<string> {
  const formData = new FormData();
  formData.append('file', file);
  return request({
    url: '/quiz/video/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 300000
  });
}
