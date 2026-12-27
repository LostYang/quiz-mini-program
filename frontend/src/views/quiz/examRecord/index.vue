<template>
  <div class="p-2 app-container quiz-exam-record-page">
    <el-card shadow="hover" class="search-panel" :class="{ 'is-collapsed': !showSearch }">
      <template #header>
        <div class="panel-heading search-panel-toggle" @click.stop="showSearch = !showSearch">
          <div>
            <span class="panel-kicker">Search Filters</span>
            <h3>筛选条件</h3>
          </div>
        </div>
      </template>
      <el-form ref="queryFormRef" :model="queryParams" :inline="true" class="query-form">
        <el-form-item label="学员ID" prop="userId">
          <el-input v-model="queryParams.userId" placeholder="请输入学员ID" clearable style="width: 140px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable style="width: 200px">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="考试状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="s in EXAM_STATUS_OPTIONS" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="及格结果" prop="passed">
          <el-select v-model="queryParams.passed" placeholder="全部" clearable style="width: 120px">
            <el-option label="及格" value="1" />
            <el-option label="未及格" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Exam Record Dataset</span>
            <h3>考试记录列表</h3>
            <p>共 {{ total }} 条考试记录（按开始时间倒序）。支持作答明细查看与导出。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:examRecord:export']" type="warning" plain icon="Download" @click="handleExport">
              导出
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="examRecordList">
        <el-table-column label="ID" align="center" prop="id" width="80" />
        <el-table-column label="学员" align="left" prop="nickname" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.nickname || `ID:${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程" align="left" prop="courseName" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.courseName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="考试蓝图" align="left" prop="blueprintName" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.blueprintName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="110">
          <template #default="scope">
            <el-tag :type="examStatusTagType(scope.row.status)">{{ examStatusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="得分" align="center" width="100">
          <template #default="scope">
            <span>{{ scope.row.score ?? '—' }} / {{ scope.row.totalScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="结果" align="center" width="85">
          <template #default="scope">
            <el-tag v-if="scope.row.passed === 1" type="success">及格</el-tag>
            <el-tag v-else-if="scope.row.passed === 0" type="danger">未及格</el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.startedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="交卷时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.submittedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="90" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="作答明细" placement="top">
              <el-button v-hasPermi="['quiz:examRecord:query']" link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <!-- 考试详情对话框（含作答明细） -->
    <el-dialog v-model="detailDialog.visible" title="考试详情与作答明细" width="960px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailDialog.record" :column="3" border size="small">
        <el-descriptions-item label="学员">{{ detailDialog.record.nickname || '—' }}</el-descriptions-item>
        <el-descriptions-item label="课程">{{ detailDialog.record.courseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="考试蓝图">{{ detailDialog.record.blueprintName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="examStatusTagType(detailDialog.record.status)">{{ examStatusLabel(detailDialog.record.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="得分">{{ detailDialog.record.score ?? '—' }} / {{ detailDialog.record.totalScore }}</el-descriptions-item>
        <el-descriptions-item label="结果">
          <el-tag v-if="detailDialog.record.passed === 1" type="success">及格</el-tag>
          <el-tag v-else-if="detailDialog.record.passed === 0" type="danger">未及格</el-tag>
          <span v-else>未交卷</span>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ parseTime(detailDialog.record.startedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="截止时间">{{ parseTime(detailDialog.record.deadlineAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="交卷时间">{{ parseTime(detailDialog.record.submittedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
      </el-descriptions>
      <h4 class="detail-section-title">作答明细（{{ detailDialog.answers.length }}）</h4>
      <el-table v-if="detailDialog.answers.length > 0" border size="small" :data="detailDialog.answers">
        <el-table-column label="题目ID" align="center" prop="questionId" width="80" />
        <el-table-column label="题干摘要" align="left" min-width="160" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.stemBrief || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="题型" align="center" width="80">
          <template #default="scope">
            <span>{{ examQuestionTypeLabel(scope.row.type) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="学员答案" align="left" min-width="120" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.userAnswer || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="正确答案" align="left" min-width="120" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.answerSnapshot || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="得分" align="center" width="70">
          <template #default="scope">
            <span>{{ scope.row.score ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="判定" align="center" width="90">
          <template #default="scope">
            <el-tag :type="examAnswerJudgeTagType(scope.row.isCorrect)">{{ examAnswerJudgeLabel(scope.row.isCorrect) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无作答记录（考试进行中尚未作答）" :image-size="80" />
    </el-dialog>
  </div>
</template>

<script setup name="QuizExamRecord" lang="ts">
import { exportExamRecord, getExamRecord, listExamAnswers, listExamRecord } from '@/api/quiz/examRecord';
import type { ExamAnswerVO, ExamAttemptVO, ExamRecordQuery } from '@/api/quiz/examRecord/types';
import {
  EXAM_STATUS_OPTIONS,
  examAnswerJudgeLabel,
  examAnswerJudgeTagType,
  examQuestionTypeLabel,
  examStatusLabel,
  examStatusTagType
} from '@/api/quiz/examRecord/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const examRecordList = ref<ExamAttemptVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<ExamRecordQuery>({
  pageNum: 1,
  pageSize: 10,
  courseId: undefined,
  userId: undefined,
  status: undefined,
  passed: undefined
});

/** 查询考试记录列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listExamRecord(queryParams.value);
    examRecordList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询课程下拉 */
const getCourseOptions = async () => {
  const res = await listCourse({ pageNum: 1, pageSize: 200 });
  courseOptions.value = res.data?.rows || [];
};
/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};
const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleQuery();
  }
});

/** 考试详情（含作答明细） */
const detailDialog = reactive<{
  visible: boolean;
  record: ExamAttemptVO | null;
  answers: ExamAnswerVO[];
}>({ visible: false, record: null, answers: [] });
const handleDetail = async (row: ExamAttemptVO) => {
  const [recordRes, answersRes] = await Promise.all([getExamRecord(row.id), listExamAnswers(row.id)]);
  detailDialog.record = recordRes.data || null;
  detailDialog.answers = answersRes.data || [];
  detailDialog.visible = true;
};

/** 按当前筛选条件导出考试记录 */
const handleExport = () => {
  modal.confirm('是否确认按当前筛选条件导出考试记录数据？').then(() => {
    const { courseId, userId, status, passed } = queryParams.value;
    exportExamRecord({ courseId, userId, status, passed });
  });
};

onMounted(() => {
  getList();
  getCourseOptions();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 600;
}
</style>
