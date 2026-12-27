<template>
  <div class="p-2 app-container quiz-msg-template-page">
    <el-tabs v-model="activeTab" class="msg-tabs">
      <!-- 模板配置：固定三场景，回填微信模板 id 与启停 -->
      <el-tab-pane label="模板配置" name="template">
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
            <el-form-item label="订阅场景" prop="scene">
              <el-select v-model="queryParams.scene" placeholder="全部" clearable style="width: 140px">
                <el-option v-for="o in MSG_SCENE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="状态" prop="status">
              <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px">
                <el-option label="启用" value="ON" />
                <el-option label="停用" value="OFF" />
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
                <span class="panel-kicker">Subscribe Template Dataset</span>
                <h3>订阅消息模板</h3>
                <p>固定学习提醒 / 考试提醒 / 新课上线三个场景；在微信公众平台申请一次性订阅模板后，将模板 id 回填至此。</p>
              </div>
              <div class="toolbar-actions">
                <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
              </div>
            </div>
          </template>

          <el-table v-loading="loading" border class="data-table" :data="templateList">
            <el-table-column label="场景" align="center" width="110">
              <template #default="scope">
                <el-tag effect="plain">{{ sceneLabel(scope.row.scene) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="场景名称" align="left" prop="name" width="110" />
            <el-table-column label="微信模板 id" align="left" min-width="200" :show-overflow-tooltip="true">
              <template #default="scope">
                <span v-if="scope.row.templateId">{{ scope.row.templateId }}</span>
                <el-tag v-else type="info" effect="plain">未配置</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" align="center" width="80">
              <template #default="scope">
                <el-tag :type="scope.row.status === 'ON' ? 'success' : 'info'">
                  {{ scope.row.status === 'ON' ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="有效订阅人数" align="center" prop="subscribeCount" width="110" />
            <el-table-column label="备注" align="left" min-width="180" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.remark || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="更新时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.updatedAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" align="center" width="90" class-name="small-padding fixed-width">
              <template #default="scope">
                <el-tooltip content="编辑模板" placement="top">
                  <el-button v-hasPermi="['quiz:msgTemplate:edit']" link type="primary" icon="Edit" @click="openEdit(scope.row)"></el-button>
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
      </el-tab-pane>

      <!-- 消息下发：手动向已订阅且有额度的学员批量下发 -->
      <el-tab-pane label="消息下发" name="send">
        <el-card shadow="hover" class="table-panel">
          <template #header>
            <div class="toolbar-shell">
              <div class="table-heading">
                <span class="panel-kicker">Subscribe Message Push</span>
                <h3>订阅消息下发</h3>
                <p>仅向「已订阅且有剩余额度」的学员下发（微信一次性订阅规则）；新课上线场景选择课程，学习/考试提醒填写 ≤20 字提醒内容。</p>
              </div>
            </div>
          </template>

          <el-form ref="sendFormRef" :model="sendForm" :rules="sendRules" label-width="90px" class="send-form">
            <el-form-item label="下发场景" prop="scene">
              <el-select v-model="sendForm.scene" placeholder="请选择场景" style="width: 220px" @change="onSceneChange">
                <el-option v-for="o in MSG_SCENE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="sendForm.scene === 'NEW_COURSE'" label="通知课程" prop="courseId">
              <el-select v-model="sendForm.courseId" placeholder="请选择上架课程" filterable style="width: 360px">
                <el-option v-for="c in courseOptions" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
            <el-form-item v-else-if="sendForm.scene" label="提醒内容" prop="content">
              <el-input
                v-model="sendForm.content"
                maxlength="20"
                show-word-limit
                placeholder="如：你已 3 天未学习，坚持打卡"
                style="width: 360px"
              />
            </el-form-item>
            <el-form-item>
              <el-button v-hasPermi="['quiz:msgSend:send']" type="primary" icon="Promotion" :loading="sending" @click="handleSend">
                立即下发
              </el-button>
            </el-form-item>
          </el-form>

          <el-alert
            v-if="sendResult"
            :title="`下发完成：应发 ${sendResult.total} 人，成功 ${sendResult.success}，失败 ${sendResult.fail}` + (sendResult.skip > 0 ? `，联调跳过 ${sendResult.skip}` : '')"
            :type="sendResult.success > 0 ? 'success' : 'warning'"
            :closable="false"
            show-icon
            class="send-result"
          />
        </el-card>
      </el-tab-pane>

      <!-- 发送日志：无论成功/失败/联调跳过均留痕 -->
      <el-tab-pane label="发送日志" name="log">
        <el-card shadow="hover" class="search-panel" :class="{ 'is-collapsed': !showLogSearch }">
          <template #header>
            <div class="panel-heading search-panel-toggle" @click.stop="showLogSearch = !showLogSearch">
              <div>
                <span class="panel-kicker">Search Filters</span>
                <h3>筛选条件</h3>
              </div>
            </div>
          </template>
          <el-form ref="logQueryFormRef" :model="logQueryParams" :inline="true" class="query-form">
            <el-form-item label="订阅场景" prop="scene">
              <el-select v-model="logQueryParams.scene" placeholder="全部" clearable style="width: 140px">
                <el-option v-for="o in MSG_SCENE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="下发状态" prop="status">
              <el-select v-model="logQueryParams.status" placeholder="全部" clearable style="width: 120px">
                <el-option v-for="o in MSG_SEND_STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="学员ID" prop="userId">
              <el-input v-model="logQueryParams.userId" placeholder="请输入学员ID" clearable style="width: 140px" @keyup.enter="handleLogQuery" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleLogQuery">搜索</el-button>
              <el-button icon="Refresh" @click="resetLogQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card shadow="hover" class="table-panel">
          <template #header>
            <div class="toolbar-shell">
              <div class="table-heading">
                <span class="panel-kicker">Send Log Dataset</span>
                <h3>下发日志</h3>
                <p>共 {{ logTotal }} 条记录（43101 = 用户未订阅或额度不足）。</p>
              </div>
              <div class="toolbar-actions">
                <right-toolbar v-model:show-search="showLogSearch" :search="false" @query-table="getLogList"></right-toolbar>
              </div>
            </div>
          </template>

          <el-table v-loading="logLoading" border class="data-table" :data="logList">
            <el-table-column label="场景" align="center" width="100">
              <template #default="scope">
                <el-tag effect="plain">{{ sceneLabel(scope.row.scene) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="学员" align="left" width="130" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.userNickname || `ID:${scope.row.userId}` }}</span>
              </template>
            </el-table-column>
            <el-table-column label="openid" align="left" prop="openid" min-width="150" :show-overflow-tooltip="true" />
            <el-table-column label="内容摘要" align="left" min-width="150" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.content || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="errcode" align="center" prop="errcode" width="90" />
            <el-table-column label="失败原因" align="left" min-width="180" :show-overflow-tooltip="true">
              <template #default="scope">
                <span>{{ scope.row.errmsg || '—' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" align="center" width="90">
              <template #default="scope">
                <el-tag :type="logStatusTagType(scope.row.status)">{{ logStatusLabel(scope.row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="下发时间" align="center" width="160">
              <template #default="scope">
                <span>{{ parseTime(scope.row.createdAt, '{y}-{m}-{d} {h}:{i}') || '—' }}</span>
              </template>
            </el-table-column>
          </el-table>

          <pagination
            v-show="logTotal > 0"
            v-model:page="logQueryParams.pageNum"
            v-model:limit="logQueryParams.pageSize"
            :total="logTotal"
            @pagination="getLogList"
          />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 编辑模板：回填模板 id / 启停 / 备注 -->
    <el-dialog v-model="editDialog.visible" title="编辑订阅消息模板" width="560px" append-to-body destroy-on-close>
      <el-descriptions v-if="editDialog.record" :column="1" border size="small">
        <el-descriptions-item label="订阅场景">{{ sceneLabel(editDialog.record.scene) }}（{{ editDialog.record.scene }}）</el-descriptions-item>
        <el-descriptions-item label="有效订阅人数">{{ editDialog.record.subscribeCount }} 人</el-descriptions-item>
      </el-descriptions>
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="100px" class="edit-form">
        <el-form-item label="微信模板 id" prop="templateId">
          <el-input v-model="editForm.templateId" maxlength="64" placeholder="公众平台-订阅消息-我的模板" clearable />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="editForm.status">
            <el-radio value="ON">启用</el-radio>
            <el-radio value="OFF">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="editForm.remark" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="模板字段说明等" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="cancelEdit">取 消</el-button>
          <el-button type="primary" :loading="editDialog.loading" @click="submitEdit">确 定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MsgTemplate" lang="ts">
import { editMsgTemplate, listMsgSendLog, listMsgTemplate, sendMsgSubscribe } from '@/api/quiz/msgTemplate';
import type { MessageSendLogQuery, MessageSendLogVO, MessageTemplateEditForm, MessageTemplateQuery, MessageTemplateVO, MsgSendResult } from '@/api/quiz/msgTemplate/types';
import { MSG_SCENE_OPTIONS, MSG_SCENE_LABEL, MSG_SEND_STATUS_OPTIONS } from '@/api/quiz/msgTemplate/types';
import { listCourse } from '@/api/quiz/course';
import type { CourseVO } from '@/api/quiz/course/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import modal from '@/plugins/modal';
import { parseTime } from '@/utils/ruoyi';

const activeTab = ref('template');
const sceneLabel = (scene: string) => MSG_SCENE_LABEL[scene] || scene;
const logStatusLabel = (status: string) => MSG_SEND_STATUS_OPTIONS.find((o) => o.value === status)?.label || status;
const logStatusTagType = (status: string) => (status === 'SUCCESS' ? 'success' : status === 'SKIP' ? 'info' : 'danger');

// ---------------- 模板配置 ----------------
const templateList = ref<MessageTemplateVO[]>([]);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const queryParams = ref<MessageTemplateQuery>({
  pageNum: 1,
  pageSize: 10,
  scene: undefined,
  status: undefined
});

/** 查询模板列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listMsgTemplate(queryParams.value);
    templateList.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  });
};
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

/** 编辑模板弹窗 */
const editFormRef = ref<ElFormInstance>();
const editDialog = reactive<{
  visible: boolean;
  loading: boolean;
  record: MessageTemplateVO | null;
}>({ visible: false, loading: false, record: null });
const editForm = ref<MessageTemplateEditForm>({ id: '', templateId: '', status: 'ON', remark: '' });
const editRules = {
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
};

const openEdit = (row: MessageTemplateVO) => {
  editDialog.record = row;
  editForm.value = { id: row.id, templateId: row.templateId || '', status: row.status, remark: row.remark || '' };
  editDialog.visible = true;
};
const cancelEdit = () => {
  editDialog.visible = false;
};
const submitEdit = async () => {
  await editFormRef.value?.validate();
  editDialog.loading = true;
  try {
    await editMsgTemplate(editForm.value);
    modal.msgSuccess('保存成功');
    editDialog.visible = false;
    getList();
  } finally {
    editDialog.loading = false;
  }
};

// ---------------- 消息下发 ----------------
const sendFormRef = ref<ElFormInstance>();
const sendForm = ref<{ scene?: string; courseId?: string | number; content?: string }>({ scene: 'NEW_COURSE' });
const sendRules = {
  scene: [{ required: true, message: '请选择下发场景', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择通知课程', trigger: 'change' }],
  content: [{ required: true, message: '请输入提醒内容', trigger: 'blur' }]
};
const sending = ref(false);
const sendResult = ref<MsgSendResult | null>(null);
const courseOptions = ref<CourseVO[]>([]);
let courseLoaded = false;

/** 场景切换时清空关联字段（课程/内容互斥） */
const onSceneChange = () => {
  sendForm.value.courseId = undefined;
  sendForm.value.content = '';
  sendResult.value = null;
};

/** 加载上架课程下拉（进入下发 tab 时懒加载一次） */
const getCourseOptions = async () => {
  if (courseLoaded) {
    return;
  }
  const res = await listCourse({ pageNum: 1, pageSize: 200, status: 'ON' } as any);
  courseOptions.value = res.data?.rows || [];
  courseLoaded = true;
};

/** 立即下发（二次确认后批量发送） */
const handleSend = async () => {
  await sendFormRef.value?.validate();
  modal.confirm(`确认向已订阅且有剩余额度的学员下发「${sceneLabel(sendForm.value.scene!)}」消息吗？`).then(async () => {
    sending.value = true;
    try {
      const res = await sendMsgSubscribe(sendForm.value);
      sendResult.value = res.data;
      modal.msgSuccess('下发完成');
      getLogList();
    } finally {
      sending.value = false;
    }
  });
};

// ---------------- 发送日志 ----------------
const logList = ref<MessageSendLogVO[]>([]);
const logTotal = ref(0);
const logLoading = ref(false);
const { showSearch: showLogSearch } = useSearchToggle();
const logQueryFormRef = ref<ElFormInstance>();
const logQueryParams = ref<MessageSendLogQuery>({
  pageNum: 1,
  pageSize: 10,
  scene: undefined,
  status: undefined,
  userId: undefined
});

const getLogList = async () => {
  logLoading.value = true;
  try {
    const res = await listMsgSendLog(logQueryParams.value);
    logList.value = res.data?.rows || [];
    logTotal.value = res.data?.total || 0;
  } finally {
    logLoading.value = false;
  }
};
const handleLogQuery = () => {
  logQueryParams.value.pageNum = 1;
  getLogList();
};
const { resetQuery: resetLogQuery } = useSearchReset({
  queryFormRef: logQueryFormRef,
  queryParams: logQueryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleLogQuery();
  }
});

watch(activeTab, (tab) => {
  if (tab === 'send') {
    getCourseOptions();
  } else if (tab === 'log' && logList.value.length === 0) {
    getLogList();
  }
});

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.msg-tabs {
  :deep(.el-tabs__header) {
    background: #fff;
    margin-bottom: 12px;
    padding: 0 12px;
    border-radius: 6px;
  }
}

.send-form {
  max-width: 560px;
}

.send-result {
  margin-top: 12px;
}

.edit-form {
  margin-top: 16px;
}
</style>
