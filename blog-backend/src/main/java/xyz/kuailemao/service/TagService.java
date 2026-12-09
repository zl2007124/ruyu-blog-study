package xyz.kuailemao.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.kuailemao.domain.DTO.SearchTagDTO;
import xyz.kuailemao.domain.DTO.TagDTO;
import xyz.kuailemao.domain.entity.ArticleTag;
import xyz.kuailemao.domain.entity.Tag;
import xyz.kuailemao.domain.vo.TagVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleTagMapper;
import xyz.kuailemao.mapper.TagMapper;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 标签管理与分类CRUD类似，使用普通循环方便阅读。 */
@Service
public class TagService {
    @Resource
    private TagMapper tagMapper;
    @Resource
    private ArticleTagMapper articleTagMapper;

    public List<TagVO> list(boolean publicOnly) {
        return tagMapper.selectTagViews(null, null, null, null, publicOnly);
    }

    public List<TagVO> search(SearchTagDTO search) {
        if (search == null) throw new BusinessException("搜索条件不能为空");
        if (search.getStartTime() != null && search.getEndTime() != null
                && search.getStartTime().after(search.getEndTime())) {
            throw new BusinessException("开始时间不能晚于结束时间");
        }
        String name = search.getTagName();
        if (name != null) name = name.trim();
        return tagMapper.selectTagViews(null, name, search.getStartTime(), search.getEndTime(), false);
    }

    public TagVO getById(Long id) {
        checkId(id);
        List<TagVO> tags = tagMapper.selectTagViews(id, null, null, null, false);
        if (tags.isEmpty()) throw new BusinessException("标签不存在");
        return tags.get(0);
    }

    @Transactional(rollbackFor = Exception.class)
    public void add(TagDTO dto) {
        String name = checkName(dto);
        checkDuplicate(name, null);
        Tag tag = new Tag();
        tag.setTagName(name);
        tag.setCreateTime(new Date());
        tag.setUpdateTime(tag.getCreateTime());
        tag.setIsDeleted(0);
        if (tagMapper.insert(tag) != 1) throw new BusinessException("新增标签失败");
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(TagDTO dto) {
        String name = checkName(dto);
        checkId(dto.getId());
        if (tagMapper.selectById(dto.getId()) == null) throw new BusinessException("标签不存在");
        checkDuplicate(name, dto.getId());
        Tag tag = new Tag();
        tag.setId(dto.getId());
        tag.setTagName(name);
        tag.setUpdateTime(new Date());
        if (tagMapper.updateById(tag) != 1) throw new BusinessException("修改标签失败");
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 100) {
            throw new BusinessException("请选择1至100个标签");
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : ids) {
            checkId(id);
            if (tagMapper.selectById(id) == null) throw new BusinessException("标签不存在，编号：" + id);
            uniqueIds.add(id);
        }
        QueryWrapper<ArticleTag> links = new QueryWrapper<>();
        links.in("tag_id", uniqueIds);
        if (articleTagMapper.selectCount(links) > 0) {
            throw new BusinessException("标签仍被文章关联，不能删除");
        }
        // @TableLogic 逻辑删除；同一批次放在一个事务中。
        if (tagMapper.deleteBatchIds(uniqueIds) != uniqueIds.size()) {
            throw new BusinessException("删除标签失败");
        }
    }

    private String checkName(TagDTO dto) {
        if (dto == null || dto.getTagName() == null) throw new BusinessException("标签名称不能为空");
        String name = dto.getTagName().trim();
        if (name.isBlank() || name.length() > 20) throw new BusinessException("标签名称须为1至20个字符");
        return name;
    }

    private void checkDuplicate(String name, Long excludedId) {
        QueryWrapper<Tag> query = new QueryWrapper<>();
        query.eq("tag_name", name);
        if (excludedId != null) query.ne("id", excludedId);
        if (tagMapper.selectCount(query) > 0) throw new BusinessException("标签名称已存在");
    }

    private void checkId(Long id) {
        if (id == null || id <= 0) throw new BusinessException("标签编号必须大于0");
    }
}
