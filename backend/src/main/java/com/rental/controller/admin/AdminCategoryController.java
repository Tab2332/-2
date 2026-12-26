package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.Result;
import com.rental.dto.CategorySaveDTO;
import com.rental.entity.ComputerCategory;
import com.rental.service.CategoryService;
import com.rental.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@AdminOnly
@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
@Validated
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.listWithCount());
    }

    @PostMapping
    public Result<ComputerCategory> create(@Valid @RequestBody CategorySaveDTO dto) {
        return Result.ok("分类已创建", categoryService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<ComputerCategory> update(@PathVariable Long id, @Valid @RequestBody CategorySaveDTO dto) {
        return Result.ok("分类已更新", categoryService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok("分类已删除", null);
    }
}
