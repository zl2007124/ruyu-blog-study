package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import xyz.kuailemao.domain.entity.Article;

import java.util.List;

/**
 * 文章 Mapper。
 *
 * TODO (Day 3/Day 11)：可自定义分页查询、按分类/关键词组合查询等
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    // TODO: 需要多表查询（如联表查分类名、标签）时在这里加自定义方法

    @Select("SELECT * FROM t_article WHERE status = #{status} and is_deleted = 0 ORDER BY RAND() LIMIT #{limit}")
    List<Article> selectRandomArticles(@Param("status") Integer status, @Param("limit") Integer limit);
}
