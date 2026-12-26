package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.MaintenanceSaveDTO;
import com.rental.entity.MaintenanceRecord;
import com.rental.service.MaintenanceService;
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
@RequestMapping("/api/admin/maintenances")
@RequiredArgsConstructor
@Validated
public class AdminMaintenanceController {

    private final MaintenanceService maintenanceService;

    @GetMapping
    public Result<PageResult<MaintenanceRecord>> list(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Integer status,
                                                      @RequestParam(required = false) Long computerId) {
        return Result.ok(maintenanceService.page(page, size, keyword, status, computerId));
    }

    @PostMapping
    public Result<MaintenanceRecord> create(@Valid @RequestBody MaintenanceSaveDTO dto) {
        return Result.ok("维护记录已创建", maintenanceService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<MaintenanceRecord> update(@PathVariable Long id, @Valid @RequestBody MaintenanceSaveDTO dto) {
        return Result.ok("维护记录已更新", maintenanceService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        maintenanceService.delete(id);
        return Result.ok("维护记录已删除", null);
    }
}
