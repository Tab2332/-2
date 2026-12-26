package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.PageResult;
import com.rental.dto.MaintenanceSaveDTO;
import com.rental.entity.Computer;
import com.rental.entity.MaintenanceRecord;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.MaintenanceRecordMapper;
import com.rental.security.LoginUser;
import com.rental.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 电脑维护记录服务（管理端）：定期保养、故障维修、清洁消毒的记录管理
 */
@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final MaintenanceRecordMapper maintenanceMapper;
    private final ComputerMapper computerMapper;

    public PageResult<MaintenanceRecord> page(long page, long size, String keyword, Integer status, Long computerId) {
        QueryWrapper<MaintenanceRecord> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("title", kw).or().like("computer_name", kw).or().like("handler", kw));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (computerId != null) {
            wrapper.eq("computer_id", computerId);
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<MaintenanceRecord> result = maintenanceMapper.selectPage(new Page<>(page, Math.min(size, 100)), wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), page, size);
    }

    public MaintenanceRecord create(MaintenanceSaveDTO dto) {
        Computer computer = computerMapper.selectById(dto.getComputerId());
        if (computer == null) {
            throw new BizException("所选电脑不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        MaintenanceRecord record = new MaintenanceRecord();
        record.setComputerId(computer.getId());
        record.setComputerName(computer.getName());
        record.setCreateTime(now);
        apply(record, dto, now);
        if (record.getStatus() == 1 && record.getFinishTime() == null) {
            record.setFinishTime(now);
        }
        if (record.getStartTime() == null) {
            record.setStartTime(now);
        }
        maintenanceMapper.insert(record);
        return record;
    }

    public MaintenanceRecord update(Long id, MaintenanceSaveDTO dto) {
        MaintenanceRecord record = maintenanceMapper.selectById(id);
        if (record == null) {
            throw new BizException("维护记录不存在");
        }
        Computer computer = computerMapper.selectById(dto.getComputerId());
        if (computer == null) {
            throw new BizException("所选电脑不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        record.setComputerId(computer.getId());
        record.setComputerName(computer.getName());
        apply(record, dto, now);
        if (record.getStatus() == 1 && record.getFinishTime() == null) {
            record.setFinishTime(now);
        }
        if (record.getStatus() == 0) {
            record.setFinishTime(null);
        }
        maintenanceMapper.updateById(record);
        return record;
    }

    public void delete(Long id) {
        MaintenanceRecord record = maintenanceMapper.selectById(id);
        if (record == null) {
            throw new BizException("维护记录不存在");
        }
        maintenanceMapper.deleteById(id);
    }

    private void apply(MaintenanceRecord record, MaintenanceSaveDTO dto, LocalDateTime now) {
        record.setType(dto.getType());
        record.setTitle(dto.getTitle().trim());
        record.setDescription(dto.getDescription() == null ? null : dto.getDescription().trim());
        record.setCost(dto.getCost() == null ? BigDecimal.ZERO : dto.getCost());
        record.setStatus(dto.getStatus() == null ? 0 : dto.getStatus());
        String handler = dto.getHandler() == null ? "" : dto.getHandler().trim();
        if (handler.isEmpty()) {
            LoginUser admin = UserContext.get();
            handler = admin == null ? "管理员" : (admin.getNickname() != null && !admin.getNickname().trim().isEmpty() ? admin.getNickname() : admin.getUsername());
        }
        record.setHandler(handler);
        record.setStartTime(dto.getStartTime() != null ? dto.getStartTime() : (record.getStartTime() != null ? record.getStartTime() : now));
        record.setFinishTime(dto.getFinishTime());
    }
}
