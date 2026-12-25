import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { WorkTypeOptionVO } from '@/api/quiz/course/types';

/**
 * 查询启用中的工种下拉列表
 * <p>
 * 第一切片暂复用小程序端免鉴权接口（/api/course/work-types），
 * 待「工种管理」管理端接口落地后切换至 /quiz/workType/optionselect。
 */
export function listWorkTypeOptions(): AxiosPromise<WorkTypeOptionVO[]> {
  return request({
    url: '/api/course/work-types',
    method: 'get'
  });
}
