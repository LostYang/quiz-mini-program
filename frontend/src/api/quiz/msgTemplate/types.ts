// 订阅消息类型定义（FR-K03：学习提醒/考试提醒/新课上线）
import type { PageQuery } from '@/api/types';

/** 订阅消息模板查询参数 */
export interface MessageTemplateQuery extends PageQuery {
  scene?: string;
  status?: string;
}

/** 订阅消息模板视图（含有效订阅人数） */
export interface MessageTemplateVO {
  id: string | number;
  /** 订阅场景：LEARN_REMIND/EXAM_REMIND/NEW_COURSE */
  scene: string;
  /** 场景名称 */
  name: string;
  /** 微信模板 id（未回填为 null） */
  templateId: string | null;
  /** 状态：ON/OFF */
  status: string;
  /** 备注（模板字段说明） */
  remark: string | null;
  /** 有效订阅人数（剩余额度 > 0） */
  subscribeCount: number;
  /** 更新时间 */
  updatedAt: string;
}

/** 模板编辑表单 */
export interface MessageTemplateEditForm {
  id: string | number;
  /** 微信订阅消息模板 id */
  templateId?: string;
  /** 状态：ON/OFF */
  status: string;
  /** 备注 */
  remark?: string;
}

/** 消息下发表单（新课上线带课程，学习/考试提醒带文案） */
export interface MsgSendForm {
  scene: string;
  courseId?: string | number;
  content?: string;
}

/** 下发结果统计 */
export interface MsgSendResult {
  scene: string;
  total: number;
  success: number;
  fail: number;
  skip: number;
}

/** 下发日志查询参数 */
export interface MessageSendLogQuery extends PageQuery {
  scene?: string;
  status?: string;
  userId?: string | number;
}

/** 下发日志视图 */
export interface MessageSendLogVO {
  id: string | number;
  scene: string;
  templateId: string | null;
  userId: string | number;
  userNickname: string | null;
  openid: string | null;
  content: string | null;
  errcode: number | null;
  errmsg: string | null;
  status: string;
  createdAt: string;
}

/** 订阅场景选项 */
export const MSG_SCENE_OPTIONS: { label: string; value: string }[] = [
  { label: '学习提醒', value: 'LEARN_REMIND' },
  { label: '考试提醒', value: 'EXAM_REMIND' },
  { label: '新课上线', value: 'NEW_COURSE' }
];

/** 场景中文标签 */
export const MSG_SCENE_LABEL: Record<string, string> = {
  LEARN_REMIND: '学习提醒',
  EXAM_REMIND: '考试提醒',
  NEW_COURSE: '新课上线'
};

/** 下发状态选项 */
export const MSG_SEND_STATUS_OPTIONS: { label: string; value: string }[] = [
  { label: '成功', value: 'SUCCESS' },
  { label: '失败', value: 'FAIL' },
  { label: '联调跳过', value: 'SKIP' }
];
