export function createOfflineTaskTab(taskInfo, versionsInfo, title, name) {
  return {
    taskInfo,
    title,
    name,
    activeName: 'data-develop',
    editName: '只读',
    taskVersionsInfo: versionsInfo,
    defaultVersion: versionsInfo.currentVersion,
    taskVersions: versionsInfo.caesarTaskVos || [],
    dataDevelop: {
      language: 'sql',
      codeArea: taskInfo.taskScript || '',
      logArea: '',
      executionState: '',
      isExecuting: false,
      isCodeAreaReadOnly: true,
      isVisibleLogging: true
    },
    scheduleConfig: {
      labelPosition: 'right',
      system: '',
      scheduleCategory: null,
      project: '',
      taskNodeName: '',
      taskType: '',
      priority: null,
      retryTimes: null,
      retryInterval: null,
      beginTime: '',
      taskNodeNameSuffix: '',
      period: '',
      dependency: []
    },
    scheduleList: []
  };
}
