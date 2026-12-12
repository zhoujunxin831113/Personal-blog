package com.example.blog.service;

import com.example.blog.common.PageResult;
import com.example.blog.dto.request.ArticleQueryRequest;
import com.example.blog.dto.request.ArticleSaveRequest;
import com.example.blog.dto.response.ArticleDetailVO;
import com.example.blog.dto.response.ArticleListVO;
import com.example.blog.dto.response.ArticleStatsVO;

import java.util.List;

public interface ArticleService {

    /** 公开分页列表：仅 published 且未删除，支持分类筛选与 ngram 全文搜索 */
    PageResult<ArticleListVO> listPublished(ArticleQueryRequest query);

    /** 详情；草稿仅作者可见，成功后浏览量原子 +1 */
    ArticleDetailVO getDetail(Long id, Long currentUserId);

    /** 新建；authorId 强制取当前登录用户，返回新文章 id */
    Long create(Long currentUserId, ArticleSaveRequest request);

    /** 编辑；权限下推 SQL，影响 0 行时区分 404 / 403 */
    void update(Long currentUserId, Long id, ArticleSaveRequest request);

    /** 软删除；权限下推 SQL，影响 0 行时区分 404 / 403 */
    void delete(Long currentUserId, Long id);

    /** 我的文章（含草稿），分页 */
    PageResult<ArticleListVO> listMine(Long currentUserId, ArticleQueryRequest query);

    /** 我的文章统计：文章数 + 总浏览量 */
    ArticleStatsVO getMineStats(Long currentUserId);

    /** 已发布文章的分类去重列表 */
    List<String> listCategories();
}
