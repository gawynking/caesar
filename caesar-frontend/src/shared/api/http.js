import axios from 'axios';

const http = axios.create({
  baseURL: process.env.VUE_APP_API_BASE_URL || '/caesar',
  timeout: 30000
});

let appRouter = null;

http.interceptors.request.use(config => {
  const token = sessionStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

http.interceptors.response.use(response => response, error => {
  if (error.response && error.response.status === 401) {
    sessionStorage.removeItem('token');
    sessionStorage.removeItem('loginUser');
    if (appRouter && appRouter.currentRoute.name !== 'Login') appRouter.replace({ name: 'Login' });
  }
  return Promise.reject(error);
});

export function configureHttp(router) {
  appRouter = router;
}

export default http;
