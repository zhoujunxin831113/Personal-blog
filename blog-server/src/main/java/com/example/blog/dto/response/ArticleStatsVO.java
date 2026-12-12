package com.example.blog.dto.response;

import lombok.Data;

/**
 * 个人中心统计视图：我的文章数与总浏览量，均排除软删除文章。
 */
@Data
public class ArticleStatsVO {

    /** 文章总数（含草稿） */
    private long articleCount;

    /** 全部文章浏览量之和 */
    private long totalViews;
}
