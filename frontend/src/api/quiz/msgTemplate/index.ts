// 订阅消息模块 api（FR-K03）：模板配置、消息下发、下发日志
import type { PageResult } from '@/api/types';
import type { AxiosPromise } from '@/utils/api-types';
import request from '@/utils/request';
import type {
  MessageSendLogQuery,
  MessageSendLogVO,
  MessageTemplateEditForm,
  MessageTemplateQuery,
  MessageTemplateVO,
  MsgSendForm,
  MsgSendResult
} from './types';

// 查询订阅消息模板分页列表（含有效订阅人数）
export function listMsgTemplate(query: MessageTemplateQuery): AxiosPromise<PageResult<MessageTemplateVO>> {
  return request({
    url: '/quiz/msgTemplate/list',
    method: 'get',
    params: query
  });
}

// 编辑模板（回填微信模板 id、启停、备注）
export function editMsgTemplate(data: MessageTemplateEditForm) {
  return request({
    url: '/quiz/msgTemplate/edit',
    method: 'put',
    data: data
  });
}

// 批量下发订阅消息（仅向已订阅且有剩余额度的学员下发）
export function sendMsgSubscribe(data: MsgSendForm): AxiosPromise<MsgSendResult> {
  return request({
    url: '/quiz/msgSend/send',
    method: 'post',
    data: data
  });
}

// 查询下发日志分页列表
export function listMsgSendLog(query: MessageSendLogQuery): AxiosPromise<PageResult<MessageSendLogVO>> {
  return request({
    url: '/quiz/msgSend/logs',
    method: 'get',
    params: query
  });
}
