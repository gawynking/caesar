import http from '@/shared/api/http';

export const systemApi = {
  getCurrentUser() { return http.get('/auth/current'); },
  getUsers() { return http.get('/user/getUserList'); },
  addUser(payload) { return http.post('/user/addUser', payload); },
  updateUser(payload) { return http.put('/user/updateUser', payload); },
  activateUser(params) { return http.patch('/user/activatedUser', null, { params }); },
  deactivateUser(params) { return http.patch('/user/deactivatedUser', null, { params }); },
  deleteUser(params) { return http.delete('/user/deleteUser', { params }); },
  getGroups() { return http.get('/team/getTeamList'); },
  addGroup(payload) { return http.post('/team/addTeamGroup', payload); },
  updateGroup(payload) { return http.put('/team/updateTeamGroup', payload); },
  updateGroupMembers(payload) { return http.put('/team/updateMembers', payload); },
  deleteGroup(params) { return http.delete('/team/deleteTeamGroup', { params }); },
  getDatasources() { return http.get('/datasource/getDatasourceList'); },
  addDatasource(payload) { return http.post('/datasource/addDatasource', payload); },
  deleteDatasource(params) { return http.delete('/datasource/deleteDatasource', { params }); },
  getScheduleClusters() { return http.get('/scheduler/getScheduleClusters'); },
  addScheduleCluster(payload) { return http.post('/scheduler/addScheduleCluster', payload); },
  updateScheduleCluster(payload) { return http.post('/scheduler/updateScheduleCluster', payload); },
  deleteScheduleCluster(params) { return http.delete('/scheduler/deleteScheduleCluster', { params }); },
};
