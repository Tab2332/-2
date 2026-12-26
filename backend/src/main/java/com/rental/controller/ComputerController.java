package com.rental.controller;

import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.service.ComputerService;
import com.rental.vo.ComputerVO;
import com.rental.vo.HotRankVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/computers")
@RequiredArgsConstructor
public class ComputerController {

    private final ComputerService computerService;

    @GetMapping
    public Result<PageResult<ComputerVO>> list(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "12") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long categoryId,
                                               @RequestParam(required = false) String brand,
                                               @RequestParam(required = false) BigDecimal minPrice,
                                               @RequestParam(required = false) BigDecimal maxPrice,
                                               @RequestParam(required = false) String sort,
                                               @RequestParam(required = false) Boolean availableOnly) {
        return Result.ok(computerService.pagePublic(page, size, keyword, categoryId, brand, minPrice, maxPrice, sort, availableOnly));
    }

    @GetMapping("/hot")
    public Result<List<ComputerVO>> hot() {
        return Result.ok(computerService.getHotList());
    }

    @GetMapping("/hot-rank")
    public Result<List<HotRankVO>> hotRank(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(computerService.getHotRank(limit));
    }

    @GetMapping("/brands")
    public Result<List<String>> brands() {
        return Result.ok(computerService.getBrands());
    }

    @GetMapping("/{id}")
    public Result<ComputerVO> detail(@PathVariable Long id) {
        return Result.ok(computerService.getPublicDetail(id));
    }
}
