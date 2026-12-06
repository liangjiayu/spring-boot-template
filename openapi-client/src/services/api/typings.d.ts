declare namespace API {
  type ApiErrorSchema = {
    /** HTTP 状态码 */
    status: number;
    /** 错误说明 */
    message: string;
  };

  type ArticleResponse = {
    /** 文章 ID */
    id: number;
    /** 文章标识 */
    slug: string;
    /** 文章标题 */
    title: string;
    /** 文章摘要 */
    summary?: string;
    /** 文章正文 */
    content: string;
    /** 文章状态 */
    status: "draft" | "published" | "archived";
    /** 创建时间 */
    createdAt: string;
    /** 更新时间 */
    updatedAt: string;
  };

  type CreateArticleRequest = {
    /** 文章标识，唯一且创建后不可修改 */
    slug: string;
    /** 文章标题 */
    title: string;
    /** 文章摘要，传 null 或省略表示无摘要 */
    summary?: string;
    /** 文章正文 */
    content: string;
    /** 文章状态，传 null 或省略时默认为 draft */
    status?: "draft" | "published" | "archived";
  };

  type deleteArticleParams = {
    /** 文章 ID */
    id: number;
  };

  type deleteUserParams = {
    /** 用户 ID */
    id: number;
  };

  type getArticleListParams = {
    /** 页码，从 1 开始 */
    page?: number;
    /** 每页条数 */
    size?: number;
  };

  type getArticleParams = {
    /** 文章 ID */
    id: number;
  };

  type getUserListParams = {
    /** 页码，从 1 开始 */
    page?: number;
    /** 每页条数 */
    size?: number;
    /** 用户名模糊筛选（区分大小写） */
    username?: string;
  };

  type getUserParams = {
    /** 用户 ID */
    id: number;
  };

  type PageResponseArticleResponse = {
    /** 当前页数据列表 */
    items: ArticleResponse[];
    /** 当前页码，从 1 开始 */
    page: number;
    /** 每页条数 */
    size: number;
    /** 总记录数 */
    total: number;
  };

  type PageResponseUserResponse = {
    /** 当前页数据列表 */
    items: UserResponse[];
    /** 当前页码，从 1 开始 */
    page: number;
    /** 每页条数 */
    size: number;
    /** 总记录数 */
    total: number;
  };

  type updateArticleParams = {
    /** 文章 ID */
    id: number;
  };

  type UpdateArticleRequest = {
    /** 文章标题 */
    title: string;
    /** 文章摘要，传 null 或省略会清空摘要 */
    summary?: string;
    /** 文章正文 */
    content: string;
    /** 文章状态 */
    status: "draft" | "published" | "archived";
  };

  type updateUserParams = {
    /** 用户 ID */
    id: number;
  };

  type UserRequest = {
    /** 用户名，唯一 */
    username: string;
    /** 邮箱，传 null 或省略表示无邮箱 */
    email?: string;
    /** 年龄 */
    age?: number;
  };

  type UserResponse = {
    /** 用户 ID */
    id: number;
    /** 用户名 */
    username: string;
    /** 邮箱 */
    email?: string;
    /** 年龄 */
    age?: number;
    /** 创建时间 */
    createdAt: string;
    /** 更新时间 */
    updatedAt: string;
  };
}
