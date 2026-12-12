package com.example.blog.controller;

import com.example.blog.common.PageResult;
import com.example.blog.common.Result;
import com.example.blog.dto.request.ArticleQueryRequest;
import com.example.blog.dto.request.ArticleSaveRequest;
import com.example.blog.dto.response.ArticleDetailVO;
import com.example.blog.dto.response.ArticleListVO;
import com.example.blog.dto.response.ArticleStatsVO;
import com.example.blog.security.JwtAuthFilter;
import com.example.blog.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 文章与分类接口。类上不写统一前缀，所有方法写完整路径，
 * 确保 /api/articles/mine 不被 /api/articles/{id} 的数字匹配误吞。
 */
@RestController
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    /** 公开分页列表：page/size/category/keyword */
    @GetMapping("/api/articles")
    public Result<PageResult<ArticleListVO>> list(ArticleQueryRequest query) {
        return Result.success(articleService.listPublished(query));
    }

    /** 我的文章（含草稿），需登录 */
    @GetMapping("/api/articles/mine")
    public Result<PageResult<ArticleListVO>> mine(ArticleQueryRequest query) {
        return Result.success(articleService.listMine(JwtAuthFilter.currentUserId(), query));
    }

    /** 我的文章统计：文章数 + 总浏览量，需登录 */
    @GetMapping("/api/articles/mine/stats")
    public Result<ArticleStatsVO> mineStats() {
        return Result.success(articleService.getMineStats(JwtAuthFilter.currentUserId()));
    }

    /** 公开详情；草稿仅作者可见，浏览量 +1 */
    @GetMapping("/api/articles/{id}")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.success(articleService.getDetail(id, JwtAuthFilter.currentUserId()));
    }

    /** 新建文章，需登录 */
    @PostMapping("/api/articles")
    public Result<Map<String, Long>> create(@Valid @RequestBody ArticleSaveRequest request) {
        Long id = articleService.create(JwtAuthFilter.currentUserId(), request);
        return Result.success(Map.of("id", id));
    }

    /** 编辑文章，仅作者 */
    @PutMapping("/api/articles/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody ArticleSaveRequest request) {
        articleService.update(JwtAuthFilter.currentUserId(), id, request);
        return Result.success();
    }

    /** 软删除，仅作者 */
    @DeleteMapping("/api/articles/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(JwtAuthFilter.currentUserId(), id);
        return Result.success();
    }

    /** 已发布文章的分类去重列表 */
    @GetMapping("/api/categories")
    public Result<List<String>> categories() {
        return Result.success(articleService.listCategories());
    }
}
