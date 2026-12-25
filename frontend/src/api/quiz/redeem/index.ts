import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type {
  RedeemCodeBatchForm,
  RedeemCodeBatchQuery,
  RedeemCodeBatchVO,
  RedeemCodePlainVO,
  RedeemCodeQuery,
  RedeemCodeVO
} from './types';

// 查询兑换码批次分页列表
export function listBatch(query: RedeemCodeBatchQuery): AxiosPromise<PageResult<RedeemCodeBatchVO>> {
  return request({
    url: '/quiz/redeem/batch/list',
    method: 'get',
    params: query
  });
}

// 查询批次详情
export function getBatch(id: string | number): AxiosPromise<RedeemCodeBatchVO> {
  return request({
    url: '/quiz/redeem/batch/' + id,
    method: 'get'
  });
}

// 创建批次并生成兑换码（明文码仅本次返回，前端需提示导出保存）
export function createBatch(data: RedeemCodeBatchForm): AxiosPromise<RedeemCodePlainVO[]> {
  return request({
    url: '/quiz/redeem/batch',
    method: 'post',
    data: data
  });
}

// 停用批次（其下未使用码同步作废）
export function disableBatch(id: string | number) {
  return request({
    url: `/quiz/redeem/batch/${id}/disable`,
    method: 'put'
  });
}

// 查询兑换码分页列表
export function listCode(query: RedeemCodeQuery): AxiosPromise<PageResult<RedeemCodeVO>> {
  return request({
    url: '/quiz/redeem/code/list',
    method: 'get',
    params: query
  });
}

// 作废单个兑换码（仅未使用状态可作废）
export function disableCode(id: string | number, reason?: string) {
  return request({
    url: `/quiz/redeem/code/${id}/disable`,
    method: 'put',
    data: { reason }
  });
}
