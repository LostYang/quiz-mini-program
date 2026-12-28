<template>
  <div class="p-2 app-container quiz-student-page">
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
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="queryParams.nickname" placeholder="请输入学员昵称" clearable @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable style="width: 170px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="禁用" value="BANNED" />
            <el-option label="已注销" value="DELETED" />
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
            <span class="panel-kicker">Student Dataset</span>
            <h3>学员列表</h3>
            <p>共 {{ total }} 名学员。支持资料维护、课程授权查看与账号禁用/启用。</p>
          </div>
          <div class="toolbar-actions">
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="studentList">
        <el-table-column label="ID" align="center" prop="id" width="80" />
        <el-table-column label="学员" align="left" width="170" :show-overflow-tooltip="true">
          <template #default="scope">
            <div class="student-cell">
              <el-avatar :size="28" :src="scope.row.avatar">{{ (scope.row.nickname || 'U').slice(0, 1) }}</el-avatar>
              <span>{{ scope.row.nickname || '未授权昵称' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="手机号" align="center" prop="phone" width="130">
          <template #default="scope">
            <span>{{ scope.row.phone || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="真实姓名" align="center" prop="realName" width="100">
          <template #default="scope">
            <span>{{ scope.row.realName || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="所在单位" align="left" prop="company" min-width="140" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.company || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="班级" align="center" prop="className" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.className || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="目标工种" align="center" prop="targetWorkType" width="110" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.targetWorkType || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="85">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 'DELETED'" type="info">已注销</el-tag>
            <el-tag v-else :type="scope.row.status === 'NORMAL' ? 'success' : 'danger'">
              {{ scope.row.status === 'NORMAL' ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" align="center" prop="createdAt" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="160" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button v-hasPermi="['quiz:student:query']" link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="编辑资料" placement="top">
              <el-button v-hasPermi="['quiz:student:edit']" link type="primary" icon="Edit" @click="handleEditProfile(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status !== 'DELETED'" :content="scope.row.status === 'NORMAL' ? '禁用' : '启用'" placement="top">
              <el-button
                v-hasPermi="['quiz:student:edit']"
                link
                :type="scope.row.status === 'NORMAL' ? 'danger' : 'success'"
                :icon="scope.row.status === 'NORMAL' ? 'CircleClose' : 'CircleCheck'"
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

    <!-- 学员详情对话框（含课程授权） -->
    <el-dialog v-model="detailDialog.visible" title="学员详情" width="860px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailDialog.user" :column="2" border size="small">
        <el-descriptions-item label="昵称">{{ detailDialog.user.nickname || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag v-if="detailDialog.user.status === 'DELETED'" type="info">已注销</el-tag>
          <el-tag v-else :type="detailDialog.user.status === 'NORMAL' ? 'success' : 'danger'">
            {{ detailDialog.user.status === 'NORMAL' ? '正常' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="手机号">{{ detailDialog.user.phone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="真实姓名">{{ detailDialog.user.realName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="所在单位">{{ detailDialog.user.company || '—' }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ detailDialog.user.className || '—' }}</el-descriptions-item>
        <el-descriptions-item label="目标工种">{{ detailDialog.user.targetWorkType || '—' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ parseTime(detailDialog.user.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</el-descriptions-item>
        <el-descriptions-item label="openid" :span="2">{{ detailDialog.user.openid || '—' }}</el-descriptions-item>
      </el-descriptions>
      <h4 class="detail-section-title">课程授权（{{ detailDialog.enrollments.length }}）</h4>
      <el-table v-if="detailDialog.enrollments.length > 0" border size="small" :data="detailDialog.enrollments">
        <el-table-column label="课程" prop="courseName" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="来源" align="center" width="90">
          <template #default="scope">
            <span>{{ enrollmentSourceLabel(scope.row.source) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="开通时间" align="center" width="160">
          <template #default="scope">
            <span>{{ parseTime(scope.row.startAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ scope.row.status === 'ACTIVE' ? '生效中' : '已回收' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="回收原因" align="left" min-width="130" :show-overflow-tooltip="true">
          <template #default="scope">
            <span>{{ scope.row.revokedReason || '—' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无课程授权" :image-size="80" />
    </el-dialog>

    <!-- 学员资料编辑对话框 -->
    <el-dialog v-model="profileDialog.visible" title="学员资料维护" width="520px" append-to-body destroy-on-close>
      <el-form ref="profileFormRef" :model="profileForm" label-width="90px">
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="profileForm.realName" maxlength="64" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="所在单位" prop="company">
          <el-input v-model="profileForm.company" maxlength="128" placeholder="请输入所在单位" />
        </el-form-item>
        <el-form-item label="班级" prop="className">
          <el-input v-model="profileForm.className" maxlength="64" placeholder="请输入班级" />
        </el-form-item>
        <el-form-item label="目标工种" prop="targetWorkType">
          <el-input v-model="profileForm.targetWorkType" maxlength="64" placeholder="如：低压电工" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="profileDialog.loading" @click="submitProfile">确 定</el-button>
          <el-button @click="profileDialog.visible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="QuizStudent" lang="ts">
import { changeStudentStatus, getStudent, listStudent, listStudentEnrollments, updateStudentProfile } from '@/api/quiz/student';
import type { AppUserVO, EnrollmentVO, StudentProfileForm, StudentQuery } from '@/api/quiz/student/types';
import { enrollmentSourceLabel } from '@/api/quiz/student/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const studentList = ref<AppUserVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<StudentQuery>({
  pageNum: 1,
  pageSize: 10,
  nickname: undefined,
  phone: undefined,
  status: undefined
});

/** 查询学员列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listStudent(queryParams.value);
    studentList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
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

/** 学员详情（含课程授权列表） */
const detailDialog = reactive<{
  visible: boolean;
  user: AppUserVO | null;
  enrollments: EnrollmentVO[];
}>({ visible: false, user: null, enrollments: [] });
const handleDetail = async (row: AppUserVO) => {
  const [userRes, enrollRes] = await Promise.all([getStudent(row.id), listStudentEnrollments(row.id)]);
  detailDialog.user = userRes.data || null;
  detailDialog.enrollments = enrollRes.data || [];
  detailDialog.visible = true;
};

/** 学员资料维护（user_profile upsert） */
const profileDialog = reactive<{ visible: boolean; loading: boolean; userId: string | number | null }>({
  visible: false,
  loading: false,
  userId: null
});
const profileFormRef = ref<ElFormInstance>();
const initProfileForm: StudentProfileForm = {
  realName: undefined,
  company: undefined,
  className: undefined,
  targetWorkType: undefined
};
const profileForm = reactive<StudentProfileForm>({ ...initProfileForm });
const handleEditProfile = (row: AppUserVO) => {
  profileDialog.userId = row.id;
  profileForm.realName = row.realName || undefined;
  profileForm.company = row.company || undefined;
  profileForm.className = row.className || undefined;
  profileForm.targetWorkType = row.targetWorkType || undefined;
  profileDialog.visible = true;
};
const submitProfile = async () => {
  if (profileDialog.userId === null) return;
  profileDialog.loading = true;
  try {
    await updateStudentProfile(profileDialog.userId, {
      realName: profileForm.realName,
      company: profileForm.company,
      className: profileForm.className,
      targetWorkType: profileForm.targetWorkType
    });
    modal.msgSuccess('学员资料已保存');
    profileDialog.visible = false;
    await getList();
  } finally {
    profileDialog.loading = false;
  }
};

/** 账号禁用/启用（禁用后学员端登录失效） */
const handleToggleStatus = async (row: AppUserVO) => {
  const next = row.status === 'NORMAL' ? 'BANNED' : 'NORMAL';
  const action = next === 'NORMAL' ? '启用' : '禁用';
  await modal.confirm(`确认${action}学员「${row.nickname || row.id}」？${next === 'BANNED' ? '禁用后该学员将无法登录小程序。' : ''}`);
  await changeStudentStatus(row.id, next);
  modal.msgSuccess(`${action}成功`);
  await getList();
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.student-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 600;
}
</style>
