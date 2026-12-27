import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request, { download as requestDownload } from '@/utils/request';
import type { OrderDetailVO, OrderOfflineForm, OrderQuery, OrderVO } from './types';

// 查询订单分页列表
export function listOrder(query: OrderQuery): AxiosPromise<PageResult<OrderVO>> {
  return request({
    url: '/quiz/order/list',
    method: 'get',
    params: query
  });
}

// 订单详情（含支付流水记录）
export function getOrder(id: string | number): AxiosPromise<OrderDetailVO> {
  return request({
    url: '/quiz/order/' + id,
    method: 'get'
  });
}

// 线下收款登记（订单置为已支付并开通课程授权，仅线下渠道待创建/待支付订单可登记）
export function offlineOrder(id: string | number, data: OrderOfflineForm) {
  return request({
    url: `/quiz/order/${id}/offline`,
    method: 'post',
    data: data
  });
}

// 按条件导出订单 Excel
export function exportOrder(params: OrderQuery) {
  requestDownload('quiz/order/export', params, `订单_${new Date().getTime()}.xlsx`);
}
