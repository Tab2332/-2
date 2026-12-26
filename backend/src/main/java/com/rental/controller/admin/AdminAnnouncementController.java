package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.Result;
import com.rental.dto.AnnouncementSaveDTO;
import com.rental.entity.Announcement;
import com.rental.service.AnnouncementService;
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
@RequestMapping("/api/admin/announcements")
@RequiredArgsConstructor
@Validated
public class AdminAnnouncementController {

    private final AnnouncementService announcementService;

    @GetMapping
    public Result<List<Announcement>> list() {
        return Result.ok(announcementService.listAll());
    }

    @PostMapping
    public Result<Announcement> create(@Valid @RequestBody AnnouncementSaveDTO dto) {
        return Result.ok("公告已发布", announcementService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Announcement> update(@PathVariable Long id, @Valid @RequestBody AnnouncementSaveDTO dto) {
        return Result.ok("公告已更新", announcementService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return Result.ok("公告已删除", null);
    }
}
