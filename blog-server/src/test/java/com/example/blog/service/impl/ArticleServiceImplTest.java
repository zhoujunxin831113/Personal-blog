package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.blog.common.BizException;
import com.example.blog.common.PageResult;
import com.example.blog.common.ResultCode;
import com.example.blog.dto.request.ArticleQueryRequest;
import com.example.blog.dto.request.ArticleSaveRequest;
import com.example.blog.dto.response.ArticleDetailVO;
import com.example.blog.dto.response.ArticleListVO;
import com.example.blog.entity.Article;
import com.example.blog.mapper.ArticleMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceImplTest {

    @Mock
    private ArticleMapper articleMapper;

    private ArticleServiceImpl articleService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        // 纯单元测试无 Spring 上下文，手动初始化实体 lambda 缓存
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), Article.class);
        articleService = new ArticleServiceImpl(articleMapper, objectMapper);
    }

    // ---------- 创建 ----------

    @Test
    void create_setsAuthorIdAndDefaultDraftAndTagsJson() {
        ArticleSaveRequest req = buildSaveRequest();
        req.setTags(List.of("MySQL", "随笔"));
        req.setStatus(null);

        // 模拟 MP 回填自增 id
        when(articleMapper.insert(any(Article.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Article.class).setId(7L);
            return 1;
        });

        Long id = articleService.create(1L, req);

        assertEquals(7L, id);
        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        verify(articleMapper).insert(captor.capture());
        Article saved = captor.getValue();
        assertEquals(1L, saved.getAuthorId());
        assertEquals("draft", saved.getStatus());
        assertEquals(0, saved.getViews());
        assertEquals("[\"MySQL\",\"随笔\"]", saved.getTags());
        assertNull(saved.getDeletedAt());
    }

    @Test
    void create_publishedStatusAndNullTags() {
        ArticleSaveRequest req = buildSaveRequest();
        req.setStatus("published");

        articleService.create(2L, req);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        verify(articleMapper).insert(captor.capture());
        Article saved = captor.getValue();
        assertEquals(2L, saved.getAuthorId());
        assertEquals("published", saved.getStatus());
        assertNull(saved.getTags());
    }

    // ---------- 详情 ----------

    @Test
    void getDetail_notFound_throws404() {
        when(articleMapper.selectDetailById(99L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.getDetail(99L, 1L));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
        verify(articleMapper, never()).incrViews(anyLong());
    }

    @Test
    void getDetail_draftByAuthor_incrViews() {
        ArticleDetailVO vo = buildDetailVO(5L, 1L, "draft", 0);
        when(articleMapper.selectDetailById(5L)).thenReturn(vo);

        ArticleDetailVO result = articleService.getDetail(5L, 1L);

        assertEquals(1, result.getViews());
        verify(articleMapper).incrViews(5L);
    }

    @Test
    void getDetail_draftByOther_throws404AndNoIncr() {
        ArticleDetailVO vo = buildDetailVO(5L, 1L, "draft", 3);
        when(articleMapper.selectDetailById(5L)).thenReturn(vo);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.getDetail(5L, 2L));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
        verify(articleMapper, never()).incrViews(anyLong());
    }

    @Test
    void getDetail_draftByAnonymous_throws404() {
        ArticleDetailVO vo = buildDetailVO(5L, 1L, "draft", 3);
        when(articleMapper.selectDetailById(5L)).thenReturn(vo);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.getDetail(5L, null));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void getDetail_publishedByAnonymous_incrViews() {
        ArticleDetailVO vo = buildDetailVO(6L, 1L, "published", 10);
        when(articleMapper.selectDetailById(6L)).thenReturn(vo);

        ArticleDetailVO result = articleService.getDetail(6L, null);

        assertEquals(11, result.getViews());
        verify(articleMapper).incrViews(6L);
    }

    // ---------- 编辑：权限下推 ----------

    @Test
    void update_owner_success() {
        when(articleMapper.updateArticle(any(Article.class))).thenReturn(1);

        articleService.update(1L, 10L, buildSaveRequest());

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        verify(articleMapper).updateArticle(captor.capture());
        assertEquals(10L, captor.getValue().getId());
        assertEquals(1L, captor.getValue().getAuthorId());
    }

    @Test
    void update_otherUser_throws403() {
        when(articleMapper.updateArticle(any(Article.class))).thenReturn(0);
        Article existing = new Article();
        existing.setId(10L);
        existing.setAuthorId(1L);
        when(articleMapper.selectById(10L)).thenReturn(existing);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.update(2L, 10L, buildSaveRequest()));
        assertEquals(ResultCode.FORBIDDEN.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void update_notExist_throws404() {
        when(articleMapper.updateArticle(any(Article.class))).thenReturn(0);
        when(articleMapper.selectById(404L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.update(1L, 404L, buildSaveRequest()));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void update_alreadyDeleted_throws404() {
        when(articleMapper.updateArticle(any(Article.class))).thenReturn(0);
        Article existing = new Article();
        existing.setId(10L);
        existing.setAuthorId(1L);
        when(articleMapper.selectById(10L)).thenReturn(existing);

        // 本人操作但影响 0 行 → 已软删除，404
        BizException ex = assertThrows(BizException.class,
                () -> articleService.update(1L, 10L, buildSaveRequest()));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
    }

    // ---------- 删除：软删除 ----------

    @Test
    void delete_owner_marksDeletedAtViaSql() {
        when(articleMapper.softDelete(10L, 1L)).thenReturn(1);

        articleService.delete(1L, 10L);

        verify(articleMapper).softDelete(10L, 1L);
        // 不允许物理删除
        verify(articleMapper, never()).deleteById(anyLong());
    }

    @Test
    void delete_otherUser_throws403() {
        when(articleMapper.softDelete(eq(10L), eq(2L))).thenReturn(0);
        Article existing = new Article();
        existing.setId(10L);
        existing.setAuthorId(1L);
        when(articleMapper.selectById(10L)).thenReturn(existing);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.delete(2L, 10L));
        assertEquals(ResultCode.FORBIDDEN.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void delete_notExist_throws404() {
        when(articleMapper.softDelete(anyLong(), anyLong())).thenReturn(0);
        when(articleMapper.selectById(404L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> articleService.delete(1L, 404L));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
    }

    // ---------- 列表与分页 clamp ----------

    @Test
    void listPublished_passesFiltersAndPaging() {
        ArticleListVO row = new ArticleListVO();
        row.setId(1L);
        when(articleMapper.selectPublishedList(eq("后端"), eq("MySQL"), eq(9L), eq(0L)))
                .thenReturn(List.of(row));
        when(articleMapper.countPublished("后端", "MySQL")).thenReturn(1L);

        ArticleQueryRequest query = new ArticleQueryRequest();
        query.setCategory("后端");
        query.setKeyword("MySQL");

        PageResult<ArticleListVO> result = articleService.listPublished(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals(1, result.getPage());
        assertEquals(9, result.getSize());
    }

    @Test
    void listPublished_pageZeroAndHugeSize_clamped() {
        ArticleQueryRequest query = new ArticleQueryRequest();
        query.setPage(0);
        query.setSize(999);

        articleService.listPublished(query);

        // page=1、size=50、offset=0
        verify(articleMapper).selectPublishedList(isNull(), isNull(), eq(50L), eq(0L));
    }

    @Test
    void listPublished_negativePageAndSize_clampedToDefaults() {
        ArticleQueryRequest query = new ArticleQueryRequest();
        query.setPage(-3);
        query.setSize(0);

        articleService.listPublished(query);

        verify(articleMapper).selectPublishedList(isNull(), isNull(), eq(9L), eq(0L));
    }

    @Test
    void listPublished_secondPage_offsetCorrect() {
        ArticleQueryRequest query = new ArticleQueryRequest();
        query.setPage(3);
        query.setSize(10);

        articleService.listPublished(query);

        // offset = (3-1)*10 = 20
        verify(articleMapper).selectPublishedList(isNull(), isNull(), eq(10L), eq(20L));
    }

    @Test
    void listPublished_blankKeyword_normalizedToNull() {
        ArticleQueryRequest query = new ArticleQueryRequest();
        query.setKeyword("   ");
        query.setCategory("  ");

        articleService.listPublished(query);

        verify(articleMapper).selectPublishedList(isNull(), isNull(), anyLong(), anyLong());
        verify(articleMapper).countPublished(isNull(), isNull());
    }

    // ---------- 我的文章 ----------

    @Test
    void listMine_includesDraftWithStatus() {
        ArticleListVO draft = new ArticleListVO();
        draft.setId(3L);
        draft.setStatus("draft");
        when(articleMapper.selectMineList(eq(1L), eq(9L), eq(0L))).thenReturn(List.of(draft));
        when(articleMapper.countMine(1L)).thenReturn(1L);

        PageResult<ArticleListVO> result = articleService.listMine(1L, new ArticleQueryRequest());

        assertEquals(1, result.getTotal());
        assertEquals("draft", result.getList().get(0).getStatus());
    }

    // ---------- 分类 ----------

    @Test
    void listCategories_delegatesToMapper() {
        when(articleMapper.selectCategories()).thenReturn(List.of("后端", "随笔"));

        List<String> categories = articleService.listCategories();

        assertEquals(List.of("后端", "随笔"), categories);
    }

    // ---------- helpers ----------

    private ArticleSaveRequest buildSaveRequest() {
        ArticleSaveRequest req = new ArticleSaveRequest();
        req.setTitle("测试文章标题");
        req.setContent("这是一段足够长的正文内容，超过十个字符。");
        req.setCover("/uploads/2026/12/a.png");
        req.setCategory("后端");
        return req;
    }

    private ArticleDetailVO buildDetailVO(Long id, Long authorId, String status, int views) {
        ArticleDetailVO vo = new ArticleDetailVO();
        vo.setId(id);
        vo.setAuthorId(authorId);
        vo.setStatus(status);
        vo.setViews(views);
        vo.setTitle("标题");
        vo.setContent("正文内容内容内容内容");
        return vo;
    }
}
