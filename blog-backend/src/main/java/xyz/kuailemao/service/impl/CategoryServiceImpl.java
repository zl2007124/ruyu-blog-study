package xyz.kuailemao.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.DTO.CategoryDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Category;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CategoryVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CategoryMapper;
import xyz.kuailemao.service.CategoryService;

import java.util.Date;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 查询分类，并给每个分类补充文章数量。 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Resource
    private CategoryMapper categoryMapper;

    @Resource
    private ArticleMapper articleMapper;

    /*
    * 查询所有分类*/
    @Override
    public List<CategoryVO> listAllCategory() {
        // 第 1 步：查询分类。一条记录对应一个 Category 对象。
        // Category 上的 @TableLogic 会让框架自动排除已删除的分类。
        List<Category> categories = categoryMapper.selectList(null);


        // 第 2 步：准备返回列表。里面将装入带有“文章数量”的 CategoryVO。
        List<CategoryVO> result = new ArrayList<>();

        // 第 3 步：每次拿出一个分类。例如 category.id 为 1，分类名称为 Java。
        for (Category category : categories) {
            CategoryVO categoryVO = new CategoryVO();
            categoryVO.setId(category.getId());
            categoryVO.setCategoryName(category.getCategoryName());
            categoryVO.setCreateTime(category.getCreateTime());
            categoryVO.setUpdateTime(category.getUpdateTime());

            // 第 4 步：设置条件。例如 category_id = 1，表示“属于 Java 分类的文章”。
            QueryWrapper<Article> condition = new QueryWrapper<>();
            condition.eq("category_id", category.getId());

            // 第 5 步：统计未删除文章的数量，再填写到返回对象中。
            // 当前统计不区分公开、私密、草稿状态，与复现的原方法保持一致。
            Long articleCount = articleMapper.selectCount(condition);
            categoryVO.setArticleCount(articleCount);

            // 第 6 步：把这一条处理好的结果放入列表，再处理下一个分类。
            result.add(categoryVO);
        }
        // 第 7 步：返回所有结果。只读包装保留原版 toList() 的行为，不影响读取。
        return Collections.unmodifiableList(result);


    }
    /*
    * 根据id查询分类*/
    @Override
    public CategoryVO getCategoryById(Long id) {
        Category category = categoryMapper.selectById(id);
            if (category == null) {
                throw new BusinessException("分类不存在");
            }
        CategoryVO categoryVO = new CategoryVO();
        categoryVO.setId(category.getId());
        categoryVO.setCategoryName(category.getCategoryName());
        categoryVO.setCreateTime(category.getCreateTime());
        categoryVO.setUpdateTime(category.getUpdateTime());
        return categoryVO;
    }

    @Override
    public ResponseResult<Void> addCategory(CategoryDTO categoryDTO) {
        if(categoryDTO == null)
            return ResponseResult.failure("分类信息不能为空");
        Category category = new Category();
        category.setCategoryName(categoryDTO.getCategoryName());
        category.setCreateTime(new Date());
        category.setUpdateTime(new Date());
        categoryMapper.insert(category);
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> updateCategory(CategoryDTO categoryDTO) {
        if(categoryDTO == null)
        {
            return ResponseResult.failure("分类信息不能为空");
        }
        if(categoryDTO.getId()==null)
        {
            return ResponseResult.failure("分类id不能为空");
        }
        if(categoryDTO.getCategoryName() == null)
        {
            return ResponseResult.failure("分类名称不能为空");
        }
        Category category = categoryMapper.selectById(categoryDTO.getId());
        if(category == null)
            return ResponseResult.failure("分类不存在");
        category.setUpdateTime(new Date());
        category.setCategoryName(categoryDTO.getCategoryName());
        int row = categoryMapper.updateById(category);
        if(row == 0)
            return ResponseResult.failure("分类更新失败");
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> deleteCategoryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseResult.failure("请选择要删除的分类");
        }
        for (Long id : ids) {
            if (id == null || id <= 0) {
                return ResponseResult.failure("分类ID不合法");
            }
            Category category = categoryMapper.selectById(id);
            if (category == null) {
                return ResponseResult.failure("分类不存在，ID：" + id);
            }
        }
        // 第 1 步：查询分类下是否有文章
        QueryWrapper<Article> condition = new QueryWrapper<>();
        condition.in("category_id", ids);
        long articleCount = articleMapper.selectCount(condition);
        // 第 2 步：判断分类下是否有文章
        if(articleCount > 0)
        {
            return ResponseResult.failure("分类下有文章，不能删除");
        }

        // 第 3 步：删除分类
        int count  = categoryMapper.deleteBatchIds(ids);
        // 第 4 步：判断分类是否删除成功
        if(count == 0)
            return ResponseResult.failure("分类删除失败");
        return ResponseResult.success();
    }
}
