// @ts-ignore
/* eslint-disable */
import request from "@/utils/request";

/** 分页查询文章列表 按 ID 升序分页返回 GET /api/articles */
export async function getArticleList(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getArticleListParams,
  options?: { [key: string]: any }
) {
  return request<API.PageResponseArticleResponse>("/api/articles", {
    method: "GET",
    params: {
      // page has a default value: 1
      page: "1",
      // size has a default value: 20
      size: "20",
      ...params,
    },
    ...(options || {}),
  });
}

/** 新增文章 POST /api/articles */
export async function createArticle(
  body: API.CreateArticleRequest,
  options?: { [key: string]: any }
) {
  return request<API.ArticleResponse>("/api/articles", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    data: body,
    ...(options || {}),
  });
}

/** 查询文章详情 GET /api/articles/${param0} */
export async function getArticle(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getArticleParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params;
  return request<API.ArticleResponse>(`/api/articles/${param0}`, {
    method: "GET",
    params: { ...queryParams },
    ...(options || {}),
  });
}

/** 修改文章 标识创建后不可修改；省略摘要或将其设为 null 会清空对应字段 PUT /api/articles/${param0} */
export async function updateArticle(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.updateArticleParams,
  body: API.UpdateArticleRequest,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params;
  return request<API.ArticleResponse>(`/api/articles/${param0}`, {
    method: "PUT",
    headers: {
      "Content-Type": "application/json",
    },
    params: { ...queryParams },
    data: body,
    ...(options || {}),
  });
}

/** 删除文章 DELETE /api/articles/${param0} */
export async function deleteArticle(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.deleteArticleParams,
  options?: { [key: string]: any }
) {
  const { id: param0, ...queryParams } = params;
  return request<boolean>(`/api/articles/${param0}`, {
    method: "DELETE",
    params: { ...queryParams },
    ...(options || {}),
  });
}
