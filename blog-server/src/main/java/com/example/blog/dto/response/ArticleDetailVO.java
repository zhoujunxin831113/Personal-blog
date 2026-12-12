package com.example.blog.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章详情视图。含 Markdown 原文 content（前端 markdown-it + DOMPurify 渲染），
 * 以及作者信息。views 为自增后的最新值。
 */
@Data
public class ArticleDetailVO {

    private Long id;

    private Long authorId;

    private String title;

    private String content;

    private String cover;

    private String category;

    private List<String> tags;

    private String status;

    private Integer views;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String authorName;

    private String username;

    private String authorAvatar;
}
