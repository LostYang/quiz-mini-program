<template>
  <div class="p-2 app-container quiz-enrollment-page">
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
        <el-form-item label="学员昵称" prop="userNickname">
          <el-input v-model="queryParams.userNickname" placeholder="请输入学员昵称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="queryParams.courseId" placeholder="全部课程" clearable filterable>
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源" prop="source">
          <el-select v-model="queryParams.source" placeholder="全部来源" clearable>
            <el-option v-for="s in sourceOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable>
            <el-option label="生效" value="ACTIVE" />
            <el-option label="已回收" value="REVOKED" />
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
            <span class="panel-kicker">Enrollment Dataset</span>
            <h3>课程授权</h3>
            <p>共 {{ total }} 条授权记录。购买后长期有效；回收仅限违规/错误开通/转班，不退款。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:enrollment:add']" type="primary" plain icon="Plus" @click="handleGrant">
              手动开通
            </el-button>
            <el-button v-hasPermi="['quiz:enrollment:add']" type="success" plain icon="Upload" @click="handleBatchOpen">
              批量开通
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="enrollmentList">
        <el-table-column label="学员" align="left" prop="userNickname" width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.userNickname || `ID ${scope.row.userId}` }}</span>
          </template>
        </el-table-column>
        <el-table-column label="课程" align="left" prop="courseName" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="来源" align="center" prop="source" width="100">
          <template #default="scope">
            <el-tag :type="sourceTagType(scope.row.source)" effect="plain">{{ sourceText(scope.row.source) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="关联单据" align="center" width="150">
          <template #default="scope">
            <span class="ref-text">
              {{ scope.row.orderId ? `订单 ${scope.row.orderId}` : scope.row.redeemCodeId ? `兑换码 ${scope.row.redeemCodeId}` : '—' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="开通时间" align="center" prop="startAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.startAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ scope.row.status === 'ACTIVE' ? '生效' : '已回收' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="回收原因" align="center" prop="revokedReason" width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.revokedReason || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="100" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="回收授权（不退款）" placement="top">
              <el-button
                v-if="scope.row.status === 'ACTIVE'"
                v-hasPermi="['quiz:enrollment:revoke']"
                link
                type="danger"
                icon="CircleClose"
                @click="handleRevoke(scope.row)"
              ></el-button>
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

    <!-- 手动开通对话框 -->
    <el-dialog v-model="grantDialog.visible" title="手动开通课程" width="560px" append-to-body destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="适用场景：线下收费、赠课、补课。开通后长期有效；已拥有该课程的学员不会重复开通。"
        class="grant-alert"
      />
      <el-form ref="grantFormRef" :model="grantForm" :rules="grantRules" label-width="90px">
        <el-form-item label="学员 ID" prop="userId">
          <el-input v-model="grantForm.userId" placeholder="请输入学员（app_user）ID" />
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="grantForm.courseId" placeholder="请选择课程" filterable style="width: 100%">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开通来源" prop="source">
          <el-select v-model="grantForm.source" style="width: 100%">
            <el-option label="手动开通" value="MANUAL" />
            <el-option label="免费课程" value="FREE" />
            <el-option label="线下收费" value="OFFLINE" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitGrant">确 定</el-button>
          <el-button @click="grantDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 批量开通对话框（FR-AU05：粘贴名单或 Excel 导入） -->
    <el-dialog v-model="batchDialog.visible" title="批量开通学员" width="680px" append-to-body destroy-on-close>
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="适用场景：企业团报、线下开班、赠课。按学员已绑定的手机号开通指定课程；逐条独立处理，失败条不阻断整批。"
        class="grant-alert"
      />
      <el-form ref="batchFormRef" :model="batchForm" :rules="batchRules" label-width="90px">
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="batchForm.courseId" placeholder="请选择课程" filterable style="width: 100%">
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开通来源" prop="source">
          <el-select v-model="batchForm.source" style="width: 100%">
            <el-option label="线下收费（团报/开班）" value="OFFLINE" />
            <el-option label="赠课" value="GIFT" />
            <el-option label="人工调整" value="MANUAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="开通名单">
          <el-tabs v-model="batchDialog.tab" class="batch-tabs">
            <el-tab-pane label="Excel 导入" name="excel">
              <div class="batch-upload">
                <el-upload
                  ref="batchUploadRef"
                  :auto-upload="false"
                  :limit="1"
                  accept=".xlsx,.xls"
                  :on-change="handleFileChange"
                  :on-remove="() => (batchFile = undefined)"
                >
                  <template #trigger>
                    <el-button type="primary" plain icon="Upload">选择 Excel 文件</el-button>
                  </template>
                  <el-button link type="primary" icon="Download" class="tpl-btn" @click="downloadTemplate">下载模板</el-button>
                </el-upload>
                <div class="upload-tip">模板仅一列「手机号」，每行一个；未绑手机号的学员会标记失败</div>
              </div>
            </el-tab-pane>
            <el-tab-pane label="粘贴手机号" name="text">
              <el-input
                v-model="batchForm.phoneText"
                type="textarea"
                :rows="6"
                placeholder="每行一个手机号，也可用逗号分隔；单批最多 500 个"
              />
            </el-tab-pane>
          </el-tabs>
        </el-form-item>
      </el-form>
      <!-- 处理结果 -->
      <div v-if="batchResult" class="batch-result">
        <div class="result-summary">
          <el-tag type="info">共 {{ batchResult.total }} 条</el-tag>
          <el-tag type="success">新开通 {{ batchResult.granted }}</el-tag>
          <el-tag type="warning">已拥有 {{ batchResult.skipped }}</el-tag>
          <el-tag type="danger">失败 {{ batchResult.failed }}</el-tag>
        </div>
        <el-table :data="batchResult.items" border max-height="260" size="small">
          <el-table-column label="手机号" prop="phone" width="130" />
          <el-table-column label="结果" align="center" width="120">
            <template #default="scope">
              <el-tag :type="statusTag(scope.row.status)" size="small">{{ statusText(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="说明" prop="reason" :show-overflow-tooltip="true" />
        </el-table>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="batchDialog.submitting" @click="submitBatch">开始开通</el-button>
          <el-button @click="batchDialog.visible = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 回收对话框 -->
    <el-dialog v-model="revokeDialog.visible" title="回收课程授权" width="520px" append-to-body destroy-on-close>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="回收仅限违规、错误开通、转班场景，需填写原因；课程为虚拟内容，回收不退款。"
        class="grant-alert"
      />
      <el-form ref="revokeFormRef" :model="revokeForm" :rules="revokeRules" label-width="90px">
        <el-form-item label="学员">
          <el-input :model-value="revokeForm.userDesc" disabled />
        </el-form-item>
        <el-form-item label="课程">
          <el-input :model-value="revokeForm.courseDesc" disabled />
        </el-form-item>
        <el-form-item label="回收原因" prop="revokedReason">
          <el-input v-model="revokeForm.revokedReason" type="textarea" :rows="3" placeholder="必填，将记录到操作日志" maxlength="255" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="danger" @click="submitRevoke">确认回收</el-button>
          <el-button @click="revokeDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizEnrollment" lang="ts">
import { batchGrantEnrollment, batchImportEnrollment, grantEnrollment, listEnrollment, revokeEnrollment } from '@/api/quiz/enrollment';
import type { BatchGrantResultVO, EnrollmentForm, EnrollmentQuery, EnrollmentVO } from '@/api/quiz/enrollment/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseQuery, CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { download } from '@/utils/request';
import { parseTime } from '@/utils/ruoyi';

const enrollmentList = ref<EnrollmentVO[]>([]);
const courseOptions = ref<CourseVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const grantFormRef = ref<ElFormInstance>();
const revokeFormRef = ref<ElFormInstance>();

const sourceOptions = [
  { value: 'PURCHASE', label: '在线购买' },
  { value: 'REDEEM', label: '兑换码' },
  { value: 'FREE', label: '免费' },
  { value: 'MANUAL', label: '手动' },
  { value: 'OFFLINE', label: '线下' }
];

const sourceText = (source: string) => sourceOptions.find((s) => s.value === source)?.label || source;
const sourceTagType = (source: string) => {
  const map: Record<string, string> = { PURCHASE: 'warning', REDEEM: 'success', FREE: 'info', MANUAL: 'primary', OFFLINE: 'warning' };
  return map[source] || 'info';
};

const data = reactive<PageData<EnrollmentForm, EnrollmentQuery>>({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    userId: undefined,
    userNickname: '',
    courseId: undefined,
    source: '',
    status: ''
  },
  rules: {}
});

const { queryParams } = toRefs(data);

const grantDialog = reactive({ visible: false });
const grantForm = reactive<EnrollmentForm>({
  userId: undefined,
  courseId: undefined,
  source: 'MANUAL',
  revokedReason: undefined
});
const grantRules = {
  userId: [{ required: true, message: '学员 ID 不能为空', trigger: 'blur' }],
  courseId: [{ required: true, message: '课程不能为空', trigger: 'change' }]
};

const revokeDialog = reactive({ visible: false });
const revokeForm = reactive({ id: undefined as string | number | undefined, userId: undefined, courseId: undefined, userDesc: '', courseDesc: '', revokedReason: '' });
const revokeRules = {
  revokedReason: [{ required: true, message: '回收原因不能为空', trigger: 'blur' }]
};

/** 查询授权列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listEnrollment(queryParams.value);
    enrollmentList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询课程下拉 */
const getCourseOptions = async () => {
  const res = await listCourse({ pageNum: 1, pageSize: 500 } as CourseQuery);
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
/** 手动开通 */
const handleGrant = () => {
  Object.assign(grantForm, { userId: undefined, courseId: undefined, source: 'MANUAL', revokedReason: undefined });
  grantDialog.visible = true;
};
const submitGrant = () => {
  grantFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      await grantEnrollment(grantForm);
      modal.msgSuccess('开通成功');
      grantDialog.visible = false;
      await getList();
    }
  });
};
/** 批量开通（FR-AU05：Excel 导入 / 粘贴手机号） */
const batchDialog = reactive({ visible: false, tab: 'excel', submitting: false });
const batchFormRef = ref<ElFormInstance>();
const batchForm = reactive<{ courseId: string | number | undefined; source: string; phoneText: string }>({
  courseId: undefined,
  source: 'OFFLINE',
  phoneText: ''
});
const batchRules = {
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  source: [{ required: true, message: '请选择开通来源', trigger: 'change' }]
};
const batchFile = ref<File | undefined>(undefined);
const batchResult = ref<BatchGrantResultVO | undefined>(undefined);
const handleBatchOpen = () => {
  Object.assign(batchForm, { courseId: undefined, source: 'OFFLINE', phoneText: '' });
  batchFile.value = undefined;
  batchResult.value = undefined;
  batchDialog.tab = 'excel';
  batchDialog.visible = true;
};
/** 选择 Excel 文件（不自传，提交时统一处理） */
const handleFileChange = (file: any) => {
  batchFile.value = file?.raw;
};
/** 下载批量开通模板（单列手机号） */
const downloadTemplate = () => {
  download('/quiz/enrollment/batch/template', {}, `批量开通模板_${new Date().getTime()}.xlsx`);
};
/** 提交批量开通：Excel 走 FormData 上传，粘贴文本按换行/逗号解析 */
const submitBatch = () => {
  batchFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (batchDialog.tab === 'excel' && !batchFile.value) {
      modal.msgWarning('请先选择 Excel 文件');
      return;
    }
    let phones: string[] = [];
    if (batchDialog.tab === 'text') {
      phones = batchForm.phoneText
        .split(/[\n,，;；\s]+/)
        .map((p) => p.trim())
        .filter((p) => p.length > 0);
      if (!phones.length) {
        modal.msgWarning('请先填写手机号名单');
        return;
      }
      if (phones.length > 500) {
        modal.msgWarning('单批最多 500 个手机号，请分批提交');
        return;
      }
    }
    batchDialog.submitting = true;
    try {
      let res;
      if (batchDialog.tab === 'excel') {
        const formData = new FormData();
        formData.append('file', batchFile.value!);
        formData.append('courseId', String(batchForm.courseId));
        formData.append('source', batchForm.source);
        res = await batchImportEnrollment(formData);
      } else {
        res = await batchGrantEnrollment({ courseId: batchForm.courseId!, source: batchForm.source, phones });
      }
      batchResult.value = res.data;
      const r = res.data;
      modal.msgSuccess(`处理完成：新开通 ${r.granted} 条，已拥有 ${r.skipped} 条，失败 ${r.failed} 条`);
      await getList();
    } finally {
      batchDialog.submitting = false;
    }
  });
};
/** 结果状态标签 */
const statusText = (status: string) =>
  ({ GRANTED: '已开通', ALREADY: '已拥有', NOT_FOUND: '未找到学员', DUPLICATE: '手机号对应多人', ERROR: '失败' } as Record<string, string>)[status] || status;
const statusTag = (status: string) =>
  status === 'GRANTED' ? 'success' : status === 'ALREADY' ? 'warning' : 'danger';
/** 回收授权 */
const handleRevoke = (row: EnrollmentVO) => {
  Object.assign(revokeForm, {
    id: row.id,
    userId: row.userId,
    courseId: row.courseId,
    userDesc: row.userNickname || `ID ${row.userId}`,
    courseDesc: row.courseName,
    revokedReason: ''
  });
  revokeDialog.visible = true;
};
const submitRevoke = () => {
  revokeFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      await revokeEnrollment({
        userId: revokeForm.userId,
        courseId: revokeForm.courseId,
        source: undefined,
        revokedReason: revokeForm.revokedReason
      });
      modal.msgSuccess('已回收');
      revokeDialog.visible = false;
      await getList();
    }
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

.batch-tabs {
  width: 100%;
}

.batch-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tpl-btn {
  margin-left: 12px;
}

.upload-tip {
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.4;
}

.batch-result {
  margin-top: 12px;
}

.result-summary {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
}

.grant-alert {
  margin-bottom: 16px;
}

.ref-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
