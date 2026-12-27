import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { AfterSalesProcessForm, AfterSalesQuery, AfterSalesVO } from './types';

// 查询售后工单分页列表（FR-AO04）
export function listAfterSales(query: AfterSalesQuery): AxiosPromise<PageResult<AfterSalesVO>> {
  return request({
    url: '/quiz/afterSales/list',
    method: 'get',
    params: query
  });
}

// 工单详情（FR-AO04）
export function getAfterSales(id: string | number): AxiosPromise<AfterSalesVO> {
  return request({
    url: `/quiz/afterSales/${id}`,
    method: 'get'
  });
}

// 处理工单（FR-AO05：技术修复/补发授权/内容更正 + 回复学员，不退款）
export function processAfterSales(id: string | number, data: AfterSalesProcessForm) {
  return request({
    url: `/quiz/afterSales/${id}/process`,
    method: 'post',
    data: data
  });
}
