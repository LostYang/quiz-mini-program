<template>
  <div class="p-2 app-container quiz-course-page">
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
        <el-form-item label="课程名称" prop="name">
          <el-input v-model="queryParams.name" placeholder="请输入课程名称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="所属工种" prop="workTypeId">
          <el-select v-model="queryParams.workTypeId" placeholder="全部工种" clearable filterable>
            <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="收费类型" prop="chargeType">
          <el-select v-model="queryParams.chargeType" placeholder="全部" clearable>
            <el-option label="免费" value="FREE" />
            <el-option label="收费" value="PAID" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable>
            <el-option label="上架" value="ON" />
            <el-option label="下架" value="OFF" />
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
            <span class="panel-kicker">Course Dataset</span>
            <h3>课程列表</h3>
            <p>共 {{ total }} 门课程。上架后小程序端可见；下架不影响已开通学员。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['quiz:course:add']" type="primary" plain icon="Plus" @click="handleAdd">
              新增
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="courseList">
        <el-table-column label="课程名称" align="left" prop="name" min-width="180" :show-overflow-tooltip="true" />
        <el-table-column label="所属工种" align="center" prop="workTypeName" width="120" :show-overflow-tooltip="true" />
        <el-table-column label="收费类型" align="center" prop="chargeType" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.chargeType === 'FREE' ? 'info' : 'warning'">
              {{ scope.row.chargeType === 'FREE' ? '免费' : '收费' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="价格" align="right" prop="price" width="110">
          <template #default="scope">
            <span>{{ formatPrice(scope.row.price, scope.row.chargeType) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="试看配置" align="center" width="150">
          <template #default="scope">
            <span class="trial-text">
              视频 {{ scope.row.trialVideoCount || 0 }} 节 / {{ scope.row.trialMinutes || 0 }} 分钟
            </span>
          </template>
        </el-table-column>
        <el-table-column label="学习模式" align="center" prop="learnMode" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.learnMode === 'SEQUENTIAL' ? 'warning' : 'info'">
              {{ scope.row.learnMode === 'SEQUENTIAL' ? '顺序解锁' : '自由学习' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="排序" align="center" prop="sort" width="70" />
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ON' ? 'success' : 'danger'">
              {{ scope.row.status === 'ON' ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="180" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['quiz:course:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="scope.row.status === 'ON' ? '下架' : '上架'" placement="top">
              <el-button
                v-hasPermi="['quiz:course:edit']"
                link
                :type="scope.row.status === 'ON' ? 'danger' : 'success'"
                :icon="scope.row.status === 'ON' ? 'CircleClose' : 'CircleCheck'"
                @click="handleToggleStatus(scope.row)"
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

    <!-- 添加或修改课程对话框 -->
    <el-dialog
      v-model="dialog.visible"
      :title="dialog.title"
      width="680px"
      append-to-body
      destroy-on-close
      @closed="handleDialogClosed"
    >
      <el-form ref="courseFormRef" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入课程名称" maxlength="128" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属工种" prop="workTypeId">
              <el-select v-model="form.workTypeId" placeholder="请选择工种" filterable style="width: 100%">
                <el-option v-for="wt in workTypeOptions" :key="wt.id" :label="wt.name" :value="wt.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="收费类型" prop="chargeType">
              <el-radio-group v-model="form.chargeType">
                <el-radio value="FREE">免费</el-radio>
                <el-radio value="PAID">收费</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学习模式" prop="learnMode">
              <el-radio-group v-model="form.learnMode">
                <el-radio value="FREE">自由学习</el-radio>
                <el-radio value="SEQUENTIAL">顺序解锁</el-radio>
              </el-radio-group>
              <div class="field-tip">顺序解锁：学员需完成前面章节的任务点才能学习后续章节</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="9999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col v-if="form.chargeType === 'PAID'" :span="12">
            <el-form-item label="售价（元）" prop="priceYuan">
              <el-input-number
                v-model="form.priceYuan"
                :min="0.01"
                :precision="2"
                :step="1"
                controls-position="right"
                placeholder="单位：元"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col v-if="form.chargeType === 'PAID'" :span="12">
            <el-form-item label="原价（元）" prop="originalPriceYuan">
              <el-input-number
                v-model="form.originalPriceYuan"
                :min="0"
                :precision="2"
                :step="1"
                controls-position="right"
                placeholder="单位：元"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试看视频数" prop="trialVideoCount">
              <el-input-number v-model="form.trialVideoCount" :min="0" :max="99" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试看分钟数" prop="trialMinutes">
              <el-input-number v-model="form.trialMinutes" :min="0" :max="60" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试做题数" prop="trialQuestionCount">
              <el-input-number v-model="form.trialQuestionCount" :min="0" :max="999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="课程简介" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="请输入课程简介" maxlength="1000" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面地址" prop="cover">
              <el-input v-model="form.cover" placeholder="请输入封面图片 URL（OSS 地址）" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizCourse" lang="ts">
import { addCourse, changeCourseStatus, getCourse, listCourse, updateCourse } from '@/api/quiz/course';
import type { CourseForm, CourseQuery, CourseVO } from '@/api/quiz/course/types';
import { listWorkTypeOptions } from '@/api/quiz/common';
import type { WorkTypeOptionVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const courseList = ref<CourseVO[]>([]);
const workTypeOptions = ref<WorkTypeOptionVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const courseFormRef = ref<ElFormInstance>();

/** 表单金额以「元」编辑，提交时换算为「分」 */
interface CourseEditForm extends Omit<CourseForm, 'price' | 'originalPrice'> {
  priceYuan?: number;
  originalPriceYuan?: number;
}

const initFormData: CourseEditForm = {
  id: undefined,
  workTypeId: undefined,
  primarySubjectId: undefined,
  name: '',
  cover: '',
  summary: '',
  chargeType: 'FREE',
  priceYuan: undefined,
  originalPriceYuan: undefined,
  trialVideoCount: 0,
  trialMinutes: 0,
  trialQuestionCount: 0,
  sort: 0,
  status: 'OFF',
  learnMode: 'FREE'
};
const data = reactive<PageData<CourseEditForm, CourseQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: '',
    workTypeId: undefined,
    chargeType: '',
    status: ''
  },
  rules: {
    name: [{ required: true, message: '课程名称不能为空', trigger: 'blur' }],
    workTypeId: [{ required: true, message: '所属工种不能为空', trigger: 'change' }],
    chargeType: [{ required: true, message: '收费类型不能为空', trigger: 'change' }],
    priceYuan: [
      { required: true, message: '售价不能为空', trigger: 'blur' },
      { validator: (_rule: any, value: any, callback: any) => (value !== undefined && value >= 0.01 ? callback() : callback(new Error('售价需大于 0'))), trigger: 'blur' }
    ]
  }
});

const { queryParams, form, rules } = toRefs(data);
const {
  dialog,
  resetForm: reset,
  openDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: courseFormRef,
  initialFormData: initFormData
});

/** 金额展示：分转元 */
const formatPrice = (price: string | number | undefined, chargeType: string) => {
  if (chargeType !== 'PAID') return '—';
  if (price === undefined || price === null) return '—';
  return `¥${(Number(price) / 100).toFixed(2)}`;
};

/** 查询课程列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listCourse(queryParams.value);
    courseList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
/** 查询工种下拉 */
const getWorkTypes = async () => {
  const res = await listWorkTypeOptions();
  workTypeOptions.value = res.data || [];
};
/** 取消按钮 */
const cancel = () => {
  closeDialog();
};
/** 对话框关闭后重置 */
const handleDialogClosed = () => {
  reset();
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
/** 新增按钮操作 */
const handleAdd = () => {
  openDialog('新增课程');
};
/** 修改按钮操作 */
const handleUpdate = async (row: CourseVO) => {
  reset();
  const { data: detail } = await getCourse(row.id);
  Object.assign(form.value, detail, {
    priceYuan: detail.price != null ? Number(detail.price) / 100 : undefined,
    originalPriceYuan: detail.originalPrice != null ? Number(detail.originalPrice) / 100 : undefined
  });
  dialog.value = { visible: true, title: '修改课程' };
};
/** 上架/下架 */
const handleToggleStatus = async (row: CourseVO) => {
  const next = row.status === 'ON' ? 'OFF' : 'ON';
  const action = next === 'ON' ? '上架' : '下架';
  await modal.confirm(`确认将课程「${row.name}」${action}？${next === 'OFF' ? '下架后新用户不可见，已开通学员可继续访问。' : ''}`);
  await changeCourseStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};
/** 提交按钮 */
const submitForm = () => {
  courseFormRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      const { priceYuan, originalPriceYuan, ...rest } = form.value;
      const payload: CourseForm = {
        ...rest,
        price: rest.chargeType === 'PAID' && priceYuan != null ? Math.round(priceYuan * 100) : undefined,
        originalPrice: rest.chargeType === 'PAID' && originalPriceYuan != null ? Math.round(originalPriceYuan * 100) : undefined
      };
      payload.id ? await updateCourse(payload) : await addCourse(payload);
      modal.msgSuccess('操作成功');
      closeDialog();
      await getList();
    }
  });
};

onMounted(() => {
  getList();
  getWorkTypes();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.trial-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.field-tip {
  width: 100%;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.4;
}
</style>
