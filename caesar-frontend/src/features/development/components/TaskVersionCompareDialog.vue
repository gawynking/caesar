<template>
  <el-dialog title="版本比对" :visible="visible" width="94%" top="3vh" custom-class="task-version-compare-dialog" append-to-body @close="$emit('input', false)">
    <div class="version-compare-content">
      <div class="version-compare-selectors">
        <el-form inline size="small" class="version-compare-form">
          <el-form-item label="基准版本">
            <el-select v-model="oldVersion" :disabled="!hasComparison">
              <el-option v-for="item in versions" :key="'old-' + item.version" :label="'版本 ' + item.version" :value="item.version" :disabled="sameVersion(item.version, newVersion)" />
            </el-select>
          </el-form-item>
          <i class="el-icon-right compare-direction"></i>
          <el-form-item label="对比版本">
            <el-select v-model="newVersion" :disabled="!hasComparison">
              <el-option v-for="item in versions" :key="'new-' + item.version" :label="'版本 ' + item.version" :value="item.version" :disabled="sameVersion(item.version, oldVersion)" />
            </el-select>
          </el-form-item>
        </el-form>
        <span class="version-compare-task">{{ taskName }}</span>
      </div>
      <code-compare v-if="oldTask && newTask" :key="String(oldVersion) + '-' + String(newVersion)" :old-value="oldTask.taskScript || ''" :new-value="newTask.taskScript || ''" :old-version="oldVersion" :new-version="newVersion" old-label="基准版本" new-label="对比版本" language="sql" class="task-version-diff" />
      <el-empty v-else :description="versions.length < 2 ? '至少需要两个已保存版本' : '当前选择的版本代码不可用'" :image-size="64" />
    </div>
  </el-dialog>
</template>

<script>
import CodeCompare from '@/shared/components/code/CodeCompare.vue';

export default {
  name: 'TaskVersionCompareDialog',
  model: { prop: 'visible', event: 'input' },
  components: { CodeCompare },
  props: {
    visible: { type: Boolean, default: false },
    taskName: { type: String, default: '' },
    versions: { type: Array, default: () => [] },
    currentVersion: { type: [String, Number], default: null }
  },
  data() { return { oldVersion: null, newVersion: null }; },
  computed: {
    hasComparison() { return this.versions.length > 1; },
    oldTask() { return this.versions.find(item => this.sameVersion(item.version, this.oldVersion)); },
    newTask() { return this.versions.find(item => this.sameVersion(item.version, this.newVersion)); }
  },
  watch: {
    visible(value) { if (value) this.initializeSelection(); },
    versions() { if (this.visible) this.initializeSelection(); }
  },
  methods: {
    sameVersion(left, right) { return left != null && right != null && String(left) === String(right); },
    initializeSelection() {
      const versions = this.versions.slice().sort((a, b) => Number(a.version) - Number(b.version));
      if (versions.length < 2) { this.oldVersion = versions[0] && versions[0].version; this.newVersion = null; return; }
      const currentIndex = versions.findIndex(item => this.sameVersion(item.version, this.currentVersion));
      const rightIndex = currentIndex > 0 ? currentIndex : versions.length - 1;
      const leftIndex = rightIndex - 1;
      this.oldVersion = versions[leftIndex].version;
      this.newVersion = versions[rightIndex].version;
    }
  }
};
</script>

<style scoped>
.version-compare-content{height:78vh;min-height:420px;display:flex;flex-direction:column;gap:12px}.version-compare-selectors{min-height:54px;display:flex;align-items:center;justify-content:space-between;gap:16px;padding:8px 14px;background:#f8fafc;border:1px solid #e5eaf1;border-radius:7px}.version-compare-form{margin:0}.version-compare-form .el-form-item{margin:0 8px 0 0}.version-compare-form .el-select{width:140px}.compare-direction{color:#94a3b8;margin:0 10px}.version-compare-task{color:#7c8ba1;font-size:12px}.task-version-diff{flex:1;min-height:0}@media(max-width:760px){.version-compare-content{height:75vh}.version-compare-selectors{align-items:flex-start;flex-direction:column}.version-compare-form{display:flex;flex-wrap:wrap}}
</style>
