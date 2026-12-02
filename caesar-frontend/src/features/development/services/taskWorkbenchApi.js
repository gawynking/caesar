import http from '@/shared/api/http';

const endpoint = '/task-workbench';

export const taskWorkbenchApi = {
  list(path, taskName) { return http.get(`${endpoint}/${path}`, { params: { taskName } }); },
  create(path, payload) { return http.post(`${endpoint}/${path}`, payload); },
  remove(path, id, taskName) { return http.delete(`${endpoint}/${path}/${id}`, { params: { taskName } }); },
  runCase(id, taskName) { return http.post(`${endpoint}/cases/${id}/run`, {}, { params: { taskName } }); },
  acknowledgeAlert(id, taskName) { return http.post(`${endpoint}/alerts/${id}/ack`, {}, { params: { taskName } }); },
  getBackfillProgress(uuid, taskName) { return http.get(`${endpoint}/backfills/${encodeURIComponent(uuid)}`, { params: { taskName } }); },
  getLatestBackfill(taskName) { return http.get(`${endpoint}/backfills/latest`, { params: { taskName } }); }
};
