package com.example.blog.service.impl;

import com.example.blog.common.BizException;
import com.example.blog.common.PageResult;
import com.example.blog.common.ResultCode;
import com.example.blog.dto.request.ArticleQueryRequest;
import com.example.blog.dto.request.ArticleSaveRequest;
import com.example.blog.dto.response.ArticleDetailVO;
import com.example.blog.dto.response.ArticleListVO;
import com.example.blog.dto.response.ArticleStatsVO;
import com.example.blog.entity.Article;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.service.ArticleService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 9;
    private static final int MAX_SIZE = 50;
    private static final String STATUS_DRAFT = "draft";

    private final ArticleMapper articleMapper;
    private final ObjectMapper objectMapper;

    @Override
    public PageResult<ArticleListVO> listPublished(ArticleQueryRequest query) {
        long page = clampPage(query.getPage());
        long size = clampSize(query.getSize());
        long offset = (page - 1) * size;

        List<ArticleListVO> list = articleMapper.selectPublishedList(
                query.getCategory(), query.getKeyword(), size, offset);
        long total = articleMapper.countPublished(query.getCategory(), query.getKeyword());
        return buildPage(list, total, page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ArticleDetailVO getDetail(Long id, Long currentUserId) {
        ArticleDetailVO detail = articleMapper.selectDetailById(id);
        if (detail == null) {
            // 不存在或已软删除，统一 404
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }
        // 草稿仅作者可见，对其他人伪装成 404，不暴露文章存在性
        if (STATUS_DRAFT.equals(detail.getStatus())
                && (currentUserId == null || !currentUserId.equals(detail.getAuthorId()))) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }

        // 同事务原子自增，返回的 views 为最新值；禁止读-改-写
        articleMapper.incrViews(id);
        detail.setViews(detail.getViews() + 1);
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long currentUserId, ArticleSaveRequest request) {
        Article article = new Article();
        // authorId 强制取登录用户，忽略前端任何传值
        article.setAuthorId(currentUserId);
        article.setTitle(request.getTitle().trim());
        article.setContent(request.getContent());
        article.setCover(normalizeBlank(request.getCover()));
        article.setCategory(normalizeBlank(request.getCategory()));
        article.setTags(toTagsJson(request.getTags()));
        article.setStatus(request.getStatus() == null ? STATUS_DRAFT : request.getStatus());
        article.setViews(0);

        articleMapper.insert(article);
        return article.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long currentUserId, Long id, ArticleSaveRequest request) {
        Article article = new Article();
        article.setId(id);
        article.setAuthorId(currentUserId);
        article.setTitle(request.getTitle().trim());
        article.setContent(request.getContent());
        article.setCover(normalizeBlank(request.getCover()));
        article.setCategory(normalizeBlank(request.getCategory()));
        article.setTags(toTagsJson(request.getTags()));
        article.setStatus(request.getStatus() == null ? STATUS_DRAFT : request.getStatus());

        // 权限与软删除条件已下推 SQL，禁止先查后判
        int affected = articleMapper.updateArticle(article);
        if (affected == 0) {
            throwOnNotOwnerOrMissing(id, currentUserId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long currentUserId, Long id) {
        int affected = articleMapper.softDelete(id, currentUserId);
        if (affected == 0) {
            throwOnNotOwnerOrMissing(id, currentUserId);
        }
    }

    @Override
    public PageResult<ArticleListVO> listMine(Long currentUserId, ArticleQueryRequest query) {
        long page = clampPage(query.getPage());
        long size = clampSize(query.getSize());
        long offset = (page - 1) * size;

        List<ArticleListVO> list = articleMapper.selectMineList(currentUserId, size, offset);
        long total = articleMapper.countMine(currentUserId);
        return buildPage(list, total, page, size);
    }

    @Override
    public ArticleStatsVO getMineStats(Long currentUserId) {
        return articleMapper.selectMineStats(currentUserId);
    }

    @Override
    public List<String> listCategories() {
        return articleMapper.selectCategories();
    }

    /**
     * 写操作影响 0 行后的判定：库中（含已软删除）不存在 → 404；
     * 存在但不属于当前用户 → 403。
     */
    private void throwOnNotOwnerOrMissing(Long id, Long currentUserId) {
        Article existing = articleMapper.selectById(id);
        if (existing == null) {
            throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (!existing.getAuthorId().equals(currentUserId)) {
            throw new BizException(ResultCode.FORBIDDEN, "只能操作自己的文章");
        }
        // 是本人但影响 0 行：文章已被软删除
        throw new BizException(ResultCode.NOT_FOUND, "文章不存在");
    }

    /** tags 列表序列化为 JSON 字符串存库；空列表归一为 null */
    private String toTagsJson(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(tags);
        } catch (JsonProcessingException e) {
            throw new BizException(ResultCode.BAD_REQUEST, "标签格式不正确");
        }
    }

    /** 纯空白字符串归一为 null，避免库里存入无意义空格 */
    private String normalizeBlank(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private long clampPage(Integer page) {
        if (page == null || page < DEFAULT_PAGE) {
            return DEFAULT_PAGE;
        }
        return page;
    }

    private long clampSize(Integer size) {
        if (size == null || size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private PageResult<ArticleListVO> buildPage(List<ArticleListVO> list, long total,
                                                long page, long size) {
        PageResult<ArticleListVO> result = new PageResult<>();
        result.setList(list);
        result.setTotal(total);
        result.setPage(page);
        result.setSize(size);
        return result;
    }
}
