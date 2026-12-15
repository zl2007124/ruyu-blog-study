package xyz.kuailemao.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import xyz.kuailemao.domain.DTO.*;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.ArticleBackVO;
import xyz.kuailemao.domain.vo.ArticleDetailVO;
import xyz.kuailemao.domain.vo.ArticleEditVO;

/**
 * 文章服务接口（Day 3 + Day 11 实现）。
 */
public interface ArticleService {

    /**
     * 分页查询文章列表（Day 3 实现 MyBatis-Plus 分页）
     */
    ResponseResult<?> listArticle(Integer page, Integer pageSize, Long categoryId, String keyword, Long tagId);

    /** 后台文章分页查询。 */
    ResponseResult<Page<ArticleBackVO>> listBackArticle(ArticleQueryDTO dto);

    /**
     * 查询文章详情（Day 11 实现：加 Redis 缓存 + 防穿透）
     */
    ResponseResult<ArticleDetailVO> getArticleDetail(Long id);

    /**
     * 新增文章
     */
    ResponseResult<Void> addArticle(ArticleAddDTO articleaddDTO);

    /**
     * 修改文章（注意：修改后要删除/更新缓存）
     */
    ResponseResult<Void> updateArticle(ArticleUpdateDTO articleUpdateDTO);

    /**
     * 删除文章
     */
    ResponseResult<Void> deleteArticle(Long id);
/*
* 编辑文章回显*/
    ResponseResult<ArticleEditVO> getArticleForEdit(Long id);
/*
* 文章置顶*/
    ResponseResult<Void> updateArticleTop(ArticleTopDTO articleTopDTO);

    /*
    * 文章状态修改*/
    ResponseResult<Void> updateArticleStatus(ArticleStatusDTO articleStatusDTO);
}
