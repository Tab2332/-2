package com.rental.controller;

import com.rental.common.Result;
import com.rental.entity.Faq;
import com.rental.service.FaqService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/faqs")
@RequiredArgsConstructor
public class FaqController {

    private final FaqService faqService;

    @GetMapping
    public Result<List<Faq>> list() {
        return Result.ok(faqService.listActive());
    }
}
