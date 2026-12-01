package xyz.kuailemao.service;


import jakarta.validation.Valid;
import xyz.kuailemao.domain.DTO.CategoryDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    /*
    * 查询所有分类*/
    List<CategoryVO> listAllCategory();
    /*
    * 根据id查询分类*/
    CategoryVO getCategoryById(Long id);

    ResponseResult<Void> addCategory(CategoryDTO categoryDTO);

    ResponseResult<Void> updateCategory(@Valid CategoryDTO categoryDTO);

    ResponseResult<Void> deleteCategoryByIds(List<Long> ids);
}
