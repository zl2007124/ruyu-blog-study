package xyz.kuailemao.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import xyz.kuailemao.domain.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import xyz.kuailemao.domain.vo.TagVO;
import java.util.Date;
import java.util.List;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {
    // 关联查询一次统计文章数，公开列表不统计私密文章和草稿。
    @Select("""
            <script>
            SELECT t.id, t.tag_name, t.create_time, t.update_time,
                   COUNT(DISTINCT a.id) AS article_count
            FROM t_tag t
            LEFT JOIN t_article_tag atg ON atg.tag_id = t.id AND atg.is_deleted = 0
            LEFT JOIN t_article a ON a.id = atg.article_id AND a.is_deleted = 0
                <if test="publicOnly">AND a.status = 1</if>
            WHERE t.is_deleted = 0
                <if test="id != null">AND t.id = #{id}</if>
                <if test="name != null and name != ''">
                    AND t.tag_name LIKE CONCAT('%', #{name}, '%')
                </if>
                <if test="start != null">AND t.create_time &gt;= #{start}</if>
                <if test="end != null">AND t.create_time &lt;= #{end}</if>
            GROUP BY t.id, t.tag_name, t.create_time, t.update_time
            ORDER BY t.create_time DESC, t.id DESC
            </script>
            """)
    List<TagVO> selectTagViews(@Param("id") Long id, @Param("name") String name,
            @Param("start") Date start, @Param("end") Date end,
            @Param("publicOnly") boolean publicOnly);
}
