package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.ComputerSaveDTO;
import com.rental.dto.StatusDTO;
import com.rental.entity.Computer;
import com.rental.service.ComputerService;
import com.rental.vo.ComputerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@AdminOnly
@RestController
@RequestMapping("/api/admin/computers")
@RequiredArgsConstructor
@Validated
public class AdminComputerController {

    private final ComputerService computerService;

    @GetMapping
    public Result<PageResult<ComputerVO>> list(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long categoryId,
                                               @RequestParam(required = false) Integer status) {
        return Result.ok(computerService.pageAdmin(page, size, keyword, categoryId, status));
    }

    @GetMapping("/{id}")
    public Result<ComputerVO> detail(@PathVariable Long id) {
        return Result.ok(computerService.getAdminDetail(id));
    }

    @PostMapping
    public Result<Computer> create(@Valid @RequestBody ComputerSaveDTO dto) {
        return Result.ok("电脑已新增并上架", computerService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Computer> update(@PathVariable Long id, @Valid @RequestBody ComputerSaveDTO dto) {
        return Result.ok("电脑信息已更新", computerService.update(id, dto));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        computerService.updateStatus(id, dto.getStatus());
        return Result.ok(dto.getStatus() == 1 ? "已上架" : "已下架", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        computerService.delete(id);
        return Result.ok("电脑已删除", null);
    }
}
