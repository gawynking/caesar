import http from '@/shared/api/http';

export const authApi = {
  login(credentials) { return http.post('/auth/login', credentials); },
  register(details) { return http.post('/auth/register', details); },
  getTeams() { return http.get('/auth/getTeamList'); },
  logout() { return http.post('/auth/logout'); }
};
