import http from '@/shared/api/http';

export const developmentApi = {
  getNavigation() { return http.get('/menu/navigation'); },
  getMenuDatabases() { return http.get('/develop/getMenuDbs'); },
  listTasks(params) { return http.get('/develop/listTask', { params }); },
  getEngines() { return http.get('/develop/getEngines'); },
  getDatabases() { return http.get('/develop/getDbs'); },
  getParameters() { return http.get('/develop/getParams'); },
  getRealtimeConfigOptions() { return http.get('/develop/getRealtimeConfigOptions'); },
  parseRealtimeConfig(taskScript) { return http.post('/develop/parseRealtimeConfig', { taskScript }); },
  applyRealtimeConfig(taskScript, config) { return http.post('/develop/applyRealtimeConfig', { taskScript, config }); },
  addTask(payload) { return http.post('/develop/addTask', payload); },
  deleteTask(params) { return http.post('/develop/deleteTask', null, { params }); },
  getCurrentTaskInfo(taskName) { return http.get('/develop/getCurrentTaskInfo', { params: { taskName } }); },
  getCurrentTaskInfoWithVersion(taskName, version) { return http.get('/develop/getCurrentTaskInfoWithVersion', { params: { taskName, version } }); },
  getTaskVersions(taskName, currentVersion) { return http.get('/develop/getTaskVersions', { params: { taskName, currentVersion } }); },
  getUserId(userName) { return http.get('/user/getUserIdFromUsername', { params: { userName } }); },
  saveTask(payload) { return http.post('/develop/saveTask', payload); },
  execute(payload) { return http.post('/develop/execute', payload, { timeout: 1800000 }); },
  refresh(payload) { return http.post('/develop/refresh', payload); }
};

export const schedulerApi = {
  getTaskSchedules(taskName) { return http.get('/scheduler/getTaskSchedules', { params: { taskName } }); },
  getBaseInfo() { return http.get('/scheduler/getScheduleBaseInfo'); },
  getDependencies(params) { return http.get('/scheduler/getTaskDependencies', { params }); },
  saveSchedule(payload) { return http.post('/scheduler/genTaskSchedule', payload); },
  releaseSchedule(params) { return http.post('/scheduler/releaseSchedule', null, { params }); },
  deleteSchedule(params) { return http.post('/scheduler/deleteTaskSchedule', null, { params }); }
};

export const reviewApi = {
  publish(payload) { return http.post('/review/publish', payload); }
};
