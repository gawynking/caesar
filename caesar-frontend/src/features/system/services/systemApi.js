import http from '@/shared/api/http';

export const systemApi = {
  validateAdmin(userName) { return http.get('/user/validAdminUser', { params: { userName } }); },
  getReviewTasks(params) { return http.get('/review/getReviewTaskList', { params }); },
  getReviewTestCases(params) { return http.get('/review/getTestCases', { params }); },
  submitReview(params) { return http.post('/review/submit', null, { params }); },
  verifyReviewTest(payload) { return http.post('/review/verificationTesting', payload); },
  getUsers() { return http.get('/user/getUserList'); },
  addUser(payload) { return http.post('/user/addUser', payload); },
  activateUser(params) { return http.patch('/user/activatedUser', null, { params }); },
  deleteUser(params) { return http.delete('/user/deleteUser', { params }); },
  getGroups() { return http.get('/team/getTeamList'); },
  addGroup(payload) { return http.post('/team/addTeamGroup', payload); },
  deleteGroup(params) { return http.delete('/team/deleteTeamGroup', { params }); },
  getDatasources() { return http.get('/datasource/getDatasourceList'); },
  addDatasource(payload) { return http.post('/datasource/addDatasource', payload); },
  deleteDatasource(params) { return http.delete('/datasource/deleteDatasource', { params }); },
  getScheduleClusters() { return http.get('/scheduler/getScheduleClusters'); },
  addScheduleCluster(payload) { return http.post('/scheduler/addScheduleCluster', payload); },
  updateScheduleCluster(payload) { return http.post('/scheduler/updateScheduleCluster', payload); },
  deleteScheduleCluster(params) { return http.delete('/scheduler/deleteScheduleCluster', { params }); },
};
