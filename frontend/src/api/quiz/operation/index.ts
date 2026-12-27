import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type {
  AnnouncementForm,
  AnnouncementQuery,
  AnnouncementVO,
  BannerForm,
  BannerVO,
  DailyChallengeQuery,
  DailyChallengeVO
} from './types';

// ==================== Banner ====================

// Banner 列表（不分页，按排序号升序；status 可选过滤）
export function listBanner(status?: string): AxiosPromise<BannerVO[]> {
  return request({
    url: '/quiz/operation/banner/list',
    method: 'get',
    params: status ? { status } : undefined
  });
}

// 新增 Banner（状态默认上线）
export function addBanner(data: BannerForm) {
  return request({
    url: '/quiz/operation/banner',
    method: 'post',
    data: data
  });
}

// 修改 Banner
export function updateBanner(data: BannerForm) {
  return request({
    url: '/quiz/operation/banner',
    method: 'put',
    data: data
  });
}

// Banner 上线/下线（status: ON 上线 / OFF 下线）
export function changeBannerStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({
    url: `/quiz/operation/banner/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除 Banner（批量）
export function delBanner(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/operation/banner/' + ids,
    method: 'delete'
  });
}

// ==================== 公告 ====================

// 公告分页查询（标题模糊、状态精确）
export function listAnnouncement(query: AnnouncementQuery): AxiosPromise<PageResult<AnnouncementVO>> {
  return request({
    url: '/quiz/operation/announcement/list',
    method: 'get',
    params: query
  });
}

// 公告详情
export function getAnnouncement(id: string | number): AxiosPromise<AnnouncementVO> {
  return request({
    url: '/quiz/operation/announcement/' + id,
    method: 'get'
  });
}

// 新增公告（状态默认上线）
export function addAnnouncement(data: AnnouncementForm) {
  return request({
    url: '/quiz/operation/announcement',
    method: 'post',
    data: data
  });
}

// 修改公告
export function updateAnnouncement(data: AnnouncementForm) {
  return request({
    url: '/quiz/operation/announcement',
    method: 'put',
    data: data
  });
}

// 公告上线/下线（status: ON 上线 / OFF 下线）
export function changeAnnouncementStatus(id: string | number, status: 'ON' | 'OFF') {
  return request({
    url: `/quiz/operation/announcement/${id}/status/${status}`,
    method: 'put'
  });
}

// 删除公告（批量）
export function delAnnouncement(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/operation/announcement/' + ids,
    method: 'delete'
  });
}

// ==================== 每日一练 ====================

// 每日一练分页查询（课程精确 + 日期范围，按日期倒序）
export function listDailyChallenge(query: DailyChallengeQuery): AxiosPromise<PageResult<DailyChallengeVO>> {
  return request({
    url: '/quiz/operation/daily/list',
    method: 'get',
    params: query
  });
}

// 新增每日一练（日期+课程唯一；questionIds 为 JSON 数组字符串）
export function addDailyChallenge(data: { challengeDate: string; courseId: string | number; questionIds: string }) {
  return request({
    url: '/quiz/operation/daily',
    method: 'post',
    data: data
  });
}

// 删除每日一练（批量）
export function delDailyChallenge(ids: (string | number)[] | string) {
  return request({
    url: '/quiz/operation/daily/' + ids,
    method: 'delete'
  });
}
