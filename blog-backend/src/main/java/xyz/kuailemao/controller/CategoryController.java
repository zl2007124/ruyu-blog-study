package xyz.kuailemao.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.CategoryDTO;
import xyz.kuailemao.domain.vo.CategoryVO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.CategoryService;

import java.util.List;

@RestController
@Tag(name= "分类相关接口")
@RequestMapping("/category")
@Validated
public class CategoryController {

    @Resource
    private CategoryService categoryService;

    @Operation(summary = "查询所有分类及文章数量")
    @AccessLimit(seconds = 60, maxCount = 30)
    @GetMapping("/list")
    public ResponseResult<List<CategoryVO>> listAllCategory() {
        // 第一步：调用业务层，得到分类列表。
        List<CategoryVO> categories = categoryService.listAllCategory();

        // 第二步：把列表放进 data，附上成功状态码和提示信息。
        return ResponseResult.success(categories);
    }
    @Operation(summary = "根据id查询分类")
    @AccessLimit(seconds = 60, maxCount = 30)
    @GetMapping("/back/get/{id}")
    public ResponseResult<CategoryVO> getCategoryById(@PathVariable(value = "id") Long id)
    {
        //调用方法返回
        CategoryVO category = categoryService.getCategoryById(id);
        return ResponseResult.success(category);
    }

    @PutMapping("/back/add")
    @LogAnnotation(module = "分类管理", operation = "新增分类")
    @Operation(summary = "添加分类")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> addCategory(@RequestBody @Valid CategoryDTO categoryDTO) {
        return categoryService.addCategory(categoryDTO);
    }

    @PostMapping("/back/update")
    @LogAnnotation(module = "分类管理", operation = "修改分类", idLabel = "分类")
    @Operation(summary = "修改分类")
    @AccessLimit(seconds = 60, maxCount = 30)
    public ResponseResult<Void> updateCategory(@RequestBody @Valid CategoryDTO categoryDTO) {
        return categoryService.updateCategory(categoryDTO);
    }
    @DeleteMapping("/back/delete")
    @LogAnnotation(module = "分类管理", operation = "删除分类", idLabel = "分类")
    @Operation(summary ="删除分类")
    @AccessLimit(seconds= 60,maxCount = 30)
    public ResponseResult<Void> deleteCategory(@RequestBody List<Long> ids) {
        return categoryService.deleteCategoryByIds(ids);
    }
}
