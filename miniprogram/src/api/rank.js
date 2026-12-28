// 成绩排行榜接口（FR-E17/FR-AP09：默认匿名，可 opt-in 实名上榜）
import { get, post } from '@/utils/request'

/**
 * 考试成绩排行榜（每人最佳成绩，前 100 名 + 本人名次）
 * @param {Number} blueprintId 考试蓝图 id
 * @returns {Promise<Object>} AppExamRankVo { blueprintName, passScore, participantCount, optIn, entries[], mine }
 */
export function apiExamRank(blueprintId) {
  return get('/api/rank/exam', { blueprintId }, true)
}

/**
 * 我的排行榜匿名/实名设置
 * @returns {Promise<Object>} AppRankSettingVo { optIn }
 */
export function apiRankSetting() {
  return get('/api/rank/setting', null, true)
}

/**
 * 更新排行榜匿名/实名设置（true=实名上榜显示昵称）
 * @param {Boolean} optIn 是否实名上榜
 */
export function apiUpdateRankSetting(optIn) {
  return post('/api/rank/setting', { optIn }, true)
}
