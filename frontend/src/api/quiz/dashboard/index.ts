import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type { DashboardAlertsVO, DashboardSummaryVO, DashboardTodayVO, DashboardTrendVO } from './types';

// 今日数据（FR-AD01/AD02）
export function getDashboardToday(): AxiosPromise<DashboardTodayVO> {
  return request({
    url: '/quiz/dashboard/today',
    method: 'get'
  });
}

// 累计概览（含学习/考试/视频表现，AS01~AS06、FR-AD08）
export function getDashboardSummary(): AxiosPromise<DashboardSummaryVO> {
  return request({
    url: '/quiz/dashboard/summary',
    method: 'get'
  });
}

// 近 N 天趋势（FR-AD03，days 上限 30）
export function getDashboardTrend(days: number): AxiosPromise<DashboardTrendVO[]> {
  return request({
    url: '/quiz/dashboard/trend',
    method: 'get',
    params: { days }
  });
}

// 运营告警（FR-AD06：支付失败/掉单/售后工单）
export function getDashboardAlerts(): AxiosPromise<DashboardAlertsVO> {
  return request({
    url: '/quiz/dashboard/alerts',
    method: 'get'
  });
}
