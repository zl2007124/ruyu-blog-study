package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.annotation.LogAnnotation;
import xyz.kuailemao.domain.DTO.SearchTagDTO;
import xyz.kuailemao.domain.DTO.TagDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.TagVO;
import xyz.kuailemao.service.TagService;
import java.util.List;

@RestController
@RequestMapping("/tag")
public class TagController {
    @Resource
    private TagService tagService;

    @GetMapping("/list")
    @AccessLimit(seconds = 60, maxCount = 60)
    public ResponseResult<List<TagVO>> list() {
        return ResponseResult.success(tagService.list(true));
    }

    @GetMapping("/back/list")
    public ResponseResult<List<TagVO>> backList() {
        return ResponseResult.success(tagService.list(false));
    }

    @PostMapping("/back/search")
    public ResponseResult<List<TagVO>> search(@RequestBody @Valid SearchTagDTO dto) {
        return ResponseResult.success(tagService.search(dto));
    }

    @GetMapping("/back/get/{id}")
    public ResponseResult<TagVO> get(@PathVariable Long id) {
        return ResponseResult.success(tagService.getById(id));
    }

    @PutMapping({"", "/back/add"})
    @LogAnnotation(module = "标签管理", operation = "新增标签")
    public ResponseResult<Void> add(@RequestBody @Valid TagDTO dto) {
        tagService.add(dto);
        return ResponseResult.success();
    }

    @PostMapping("/back/update")
    @LogAnnotation(module = "标签管理", operation = "修改标签", idLabel = "标签")
    public ResponseResult<Void> update(@RequestBody @Valid TagDTO dto) {
        tagService.update(dto);
        return ResponseResult.success();
    }

    @DeleteMapping("/back/delete")
    @LogAnnotation(module = "标签管理", operation = "删除标签", idLabel = "标签")
    public ResponseResult<Void> delete(@RequestBody List<Long> ids) {
        tagService.delete(ids);
        return ResponseResult.success();
    }
}
