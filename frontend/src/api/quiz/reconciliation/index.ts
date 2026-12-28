import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request, { download as requestDownload } from '@/utils/request';
import type { ReconciliationDailyVO, ReconciliationDetailVO, ReconciliationQuery } from './types';

// 按日汇总对账单（默认近 30 天，跨度最大 92 天）
export function summaryReconciliation(query: ReconciliationQuery): AxiosPromise<ReconciliationDailyVO[]> {
  return request({
    url: '/quiz/reconciliation/summary',
    method: 'get',
    params: query
  });
}

// 某日对账明细分页（已支付订单 + 微信交易号）
export function dayReconciliation(date: string, query: PageQuery): AxiosPromise<PageResult<ReconciliationDetailVO>> {
  return request({
    url: `/quiz/reconciliation/day/${date}`,
    method: 'get',
    params: query
  });
}

// 按日期范围导出对账单 Excel（含微信交易号，用于与虚拟支付账单核对）
export function exportReconciliation(params: ReconciliationQuery) {
  requestDownload('quiz/reconciliation/export', params, `对账单_${new Date().getTime()}.xlsx`);
}
