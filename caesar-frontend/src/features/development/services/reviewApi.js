import http from '@/shared/api/http';

export const reviewApi = {
  getCapability() { return http.get('/review/capability'); },
  getPending(params) { return http.get('/review/getReviewTaskList', { params }); },
  getReviewed(params) { return http.get('/review/getReviewedReviewTaskList', { params }); },
  getSelfTests(params) { return http.get('/review/getSelfTestResults', { params }); },
  submit(payload) { return http.post('/review/submit', null, { params: payload }); }
};
