import { type AxiosRequestConfig, create } from 'axios';

const instance = create({
  withCredentials: true,
});

/** 兼容文件上传 */
instance.interceptors.request.use((config) => {
  if (config.data instanceof FormData) {
    config.headers.delete('Content-Type');
  }
  return config;
});

/** 响应拦截器 */
instance.interceptors.response.use(
  (response) => {
    /** 根据服务端的数据结构，统一处理异常的情况 */
    // if (response?.data?.code !== 0) {
    //   return Promise.reject(response.data);
    // }
    // /** 有data的数据结构，直接返回主体数据 */
    // if (response?.data?.data) {
    //   return response.data.data;
    // }
    return response.data;
  },
  (error) => {
    return Promise.reject(error);
  },
);

async function request<T>(url: string, options?: AxiosRequestConfig) {
  return instance.request<T, T>({
    url,
    ...options,
  });
}

export default request;
