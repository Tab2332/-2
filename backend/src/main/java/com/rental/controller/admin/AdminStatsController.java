package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.Result;
import com.rental.service.StatsService;
import com.rental.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@AdminOnly
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final StatsService statsService;

    /**
     * 数据看板：默认读取 Redis 缓存（2 分钟）；传 refresh=true 时先清除缓存再重新统计
     */
    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard(@RequestParam(required = false) Boolean refresh) {
        if (Boolean.TRUE.equals(refresh)) {
            statsService.evict();
        }
        return Result.ok(statsService.dashboard());
    }
}
