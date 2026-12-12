package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.dto.response.ArticleDetailVO;
import com.example.blog.dto.response.ArticleListVO;
import com.example.blog.dto.response.ArticleStatsVO;
import com.example.blog.entity.Article;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 浏览量原子自增；只对未删除文章生效。
     */
    int incrViews(@Param("id") Long id);

    /**
     * 公开列表：仅 published 且未删除，过滤条件全部下推 SQL，固定 created_at DESC。
     */
    List<ArticleListVO> selectPublishedList(@Param("category") String category,
                                            @Param("keyword") String keyword,
                                            @Param("size") long size,
                                            @Param("offset") long offset);

    /**
     * 与公开列表同条件的总数统计。
     */
    long countPublished(@Param("category") String category,
                        @Param("keyword") String keyword);

    /**
     * 我的文章：含草稿，仅本人且未删除。
     */
    List<ArticleListVO> selectMineList(@Param("authorId") Long authorId,
                                       @Param("size") long size,
                                       @Param("offset") long offset);

    long countMine(@Param("authorId") Long authorId);

    /**
     * 我的文章统计：文章数 + 总浏览量，仅统计未删除文章。
     */
    ArticleStatsVO selectMineStats(@Param("authorId") Long authorId);

    /**
     * 详情（含作者信息），未删除才返回；草稿可见性由 Service 判定。
     */
    ArticleDetailVO selectDetailById(@Param("id") Long id);

    /**
     * 编辑：权限与软删除条件下推 SQL，禁止先查后判。
     */
    int updateArticle(@Param("article") Article article);

    /**
     * 软删除：只标记 deleted_at，不物理删除。
     */
    int softDelete(@Param("id") Long id, @Param("authorId") Long authorId);

    /**
     * 已发布文章的分类去重列表。
     */
    List<String> selectCategories();
}
