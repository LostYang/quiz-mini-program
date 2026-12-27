// 数据看板类型定义（需求 §7.1 / §7.13）

// 今日数据（FR-AD01/AD02）
export interface DashboardTodayVO {
  /** 今日新增学员数 */
  todayNewUsers: number;
  /** 今日活跃学员数（学习/练习/考试去重） */
  todayActiveUsers: number;
  /** 今日答题数（练习作答 + 考试作答） */
  todayAnswers: number;
  /** 今日开通授权数 */
  todayEnrollments: number;
  /** 今日订单数 */
  todayOrders: number;
  /** 今日 GMV（分） */
  todayGmv: number;
  /** 今日付费学员数（今日 PAID 订单去重） */
  todayPaidUsers: number;
}

// 累计概览（AS01~AS06、FR-AD08）
export interface DashboardSummaryVO {
  /** 学员总数 */
  totalUsers: number;
  /** 上架课程数 */
  totalCoursesOn: number;
  /** 已发布题目数 */
  totalQuestionsPublished: number;
  /** 生效中授权数 */
  totalEnrollmentsActive: number;
  /** 累计 GMV（分） */
  totalGmv: number;
  /** 待处理工单数（OPEN） */
  pendingTickets: number;
  /** 累计答题数（练习 + 考试） */
  totalAnswers: number;
  /** 答题正确率（百分比取整） */
  answerCorrectRate: number;
  /** 累计考试次数（已交卷） */
  examAttempts: number;
  /** 考试通过率（百分比取整） */
  examPassRate: number;
  /** 观看过视频的学员数 */
  videoLearners: number;
  /** 已完课时数 */
  videoCompletedCount: number;
  /** 课时完课率（百分比取整） */
  videoCompletedRate: number;
  /** 平均单课有效观看时长（秒） */
  avgWatchSeconds: number;
}

// 运营告警（FR-AD06）
export interface DashboardAlertsVO {
  /** 支付失败订单数 */
  failedOrders: number;
  /** 掉单数（待支付超 24 小时） */
  droppedOrders: number;
  /** 待处理工单数（OPEN） */
  openTickets: number;
  /** 处理中工单数（PROCESSING） */
  processingTickets: number;
}

// 趋势点（FR-AD03）
export interface DashboardTrendVO {
  /** 日期 yyyy-MM-dd */
  date: string;
  /** 当日新增学员数 */
  newUsers: number;
  /** 当日答题数 */
  answers: number;
}
