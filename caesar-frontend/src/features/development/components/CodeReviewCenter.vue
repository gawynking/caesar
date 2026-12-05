<template>
  <section class="review-page">
    <div class="review-toolbar">
      <div class="review-toolbar-left">
        <el-radio-group v-model="listType" size="small" @change="fetchReviewTasks">
          <el-radio-button label="pending">待审核</el-radio-button>
          <el-radio-button label="reviewed">已审核</el-radio-button>
        </el-radio-group>
        <el-tag v-if="reviewTasks.length" size="mini" effect="plain">{{ reviewTasks.length }}</el-tag>
      </div>
      <div class="review-actions">
        <el-input v-model.trim="taskKeyword" clearable prefix-icon="el-icon-search" placeholder="按任务名称筛选" @keyup.enter.native="fetchReviewTasks" @clear="fetchReviewTasks" />
        <el-button icon="el-icon-refresh" :loading="loading" @click="fetchReviewTasks">刷新</el-button>
      </div>
    </div>
    <el-table v-loading="loading" :data="reviewTasks" class="review-table" :empty-text="listType === 'pending' ? '当前没有待审核任务' : '暂无已审核记录'">
      <el-table-column prop="taskName" label="任务" min-width="190" show-overflow-tooltip />
      <el-table-column prop="version" label="版本" width="90" />
      <el-table-column prop="submitUsername" label="提交人" width="120" />
      <el-table-column prop="codeDesc" label="变更说明" min-width="220" show-overflow-tooltip />
      <el-table-column v-if="listType === 'reviewed'" label="审核结果" width="110">
        <template slot-scope="scope"><el-tag size="mini" :type="scope.row.reviewResult === 1 ? 'success' : 'danger'">{{ scope.row.reviewResult === 1 ? '通过' : '驳回' }}</el-tag></template>
      </el-table-column>
      <el-table-column v-if="listType === 'reviewed'" prop="auditMessage" label="审核意见" min-width="200" show-overflow-tooltip />
      <el-table-column prop="createTime" label="提交时间" width="180" />
      <el-table-column label="操作" width="190" align="right" fixed="right">
        <template slot-scope="scope">
          <el-button v-if="listType === 'pending'" type="text" @click="openReview(scope.row)">代码审核</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="代码审核" :visible.sync="dialogVisible" width="94%" top="3vh" custom-class="review-dialog" @closed="resetReview">
      <div class="review-content">
        <CodeCompare :old-value="oldCode" :new-value="newCode" :old-version="oldVersion" :new-version="newVersion" old-label="已发布版本" new-label="待审核版本" language="sql" class="review-diff" />
        <el-form ref="reviewForm" :model="reviewForm" label-width="84px" class="review-form">
          <el-form-item label="审核意见"><el-input v-model.trim="reviewForm.auditMessage" type="textarea" :rows="3" maxlength="512" show-word-limit resize="vertical" placeholder="填写通过或驳回原因" /></el-form-item>
        </el-form>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="submitReview(-1)">驳回</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReview(1)">通过</el-button>
      </span>
    </el-dialog>
  </section>
</template>

<script>
import CodeCompare from '@/shared/components/code/CodeCompare.vue';
import { reviewApi } from '@/features/development/services/reviewApi';

export default {
  name: 'CodeReview',
  components: { CodeCompare },
  data() {
    return {
      loading: false,
      submitting: false,
      dialogVisible: false,
      taskKeyword: '',
      listType: 'pending',
      reviewTasks: [],
      activeReview: null,
      oldCode: '',
      newCode: '',
      oldVersion: '',
      newVersion: '',
      reviewForm: { auditMessage: '' }
    };
  },
  created() { this.fetchReviewTasks(); },
  methods: {
    async fetchReviewTasks() {
      this.loading = true;
      try {
        const request = this.listType === 'pending' ? reviewApi.getPending : reviewApi.getReviewed;
        const response = await request({ taskName: this.taskKeyword });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '审核列表加载失败');
        this.reviewTasks = response.data.data.items || [];
      } catch (error) { this.$message.error(error.message || '待审核列表加载失败'); }
      finally { this.loading = false; }
    },
    openReview(task) {
      this.activeReview = task;
      this.oldCode = task.lastCode || '';
      this.newCode = task.currentCode || '';
      this.oldVersion = task.preVersion || '—';
      this.newVersion = task.version;
      this.reviewForm = { auditMessage: '' };
      this.dialogVisible = true;
    },
    resetReview() { this.activeReview = null; this.reviewForm = { auditMessage: '' }; },
    async submitReview(reviewResult) {
      if (!this.activeReview || this.submitting) return;
      this.submitting = true;
      try {
        const response = await reviewApi.submit({
          id: this.activeReview.id,
          taskId: this.activeReview.taskId,
          reviewResult,
          auditMessage: this.reviewForm.auditMessage || ''
        });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '审核提交失败');
        this.dialogVisible = false;
        this.$message.success(reviewResult === 1 ? '审核已通过' : '任务已驳回');
        await this.fetchReviewTasks();
      } catch (error) { this.$message.error(error.message || '审核提交失败'); }
      finally { this.submitting = false; }
    }
  }
};
</script>

<style scoped>
.review-page { height: 100%; min-height: 0; padding: 22px 26px; overflow: auto; background: #f5f7fb; }
.review-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.review-toolbar-left { display: flex; align-items: center; gap: 10px; }
.review-actions { display: flex; align-items: center; gap: 9px; }
.review-actions .el-input { width: 250px; }
.review-table { width: 100%; border-radius: 8px; }
.review-content { height: min(76vh, 900px); min-height: 440px; display: flex; flex-direction: column; gap: 14px; }
.review-diff { flex: 1; min-height: 0; }
.review-form { flex: 0 0 auto; }
.review-form ::v-deep .el-form-item { margin-bottom: 0; }
.dialog-footer { display: flex; justify-content: flex-end; gap: 10px; }
.dialog-footer .el-button { margin-left: 0; }
@media (max-width: 760px) { .review-page { padding: 16px 12px; } .review-toolbar { align-items: flex-start; flex-direction: column; } .review-actions { width: 100%; } .review-actions .el-input { flex: 1; width: auto; } .review-content { height: 74vh; min-height: 340px; } }
</style>
