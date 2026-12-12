package com.example.blog.dto.request;

import lombok.Data;

/**
 * 文章列表查询参数。分页边界由 Service 统一 clamp：
 * page &gt;= 1，1 &lt;= size &lt;= 50；排序固定 created_at DESC，不接收前端排序参数。
 */
@Data
public class ArticleQueryRequest {

    private Integer page = 1;

    private Integer size = 9;

    private String category;

    private String keyword;

    /** 空串归一为 null，避免 XML 里判空漏掉空白字符 */
    public String getCategory() {
        return category == null || category.trim().isEmpty() ? null : category.trim();
    }

    public String getKeyword() {
        return keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
    }
}
