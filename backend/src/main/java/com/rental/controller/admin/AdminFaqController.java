package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.Result;
import com.rental.dto.FaqSaveDTO;
import com.rental.entity.Faq;
import com.rental.service.FaqService;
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
@RequestMapping("/api/admin/faqs")
@RequiredArgsConstructor
@Validated
public class AdminFaqController {

    private final FaqService faqService;

    @GetMapping
    public Result<List<Faq>> list() {
        return Result.ok(faqService.listAll());
    }

    @PostMapping
    public Result<Faq> create(@Valid @RequestBody FaqSaveDTO dto) {
        return Result.ok("问题已新增", faqService.create(dto));
    }

    @PutMapping("/{id}")
    public Result<Faq> update(@PathVariable Long id, @Valid @RequestBody FaqSaveDTO dto) {
        return Result.ok("问题已更新", faqService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        faqService.delete(id);
        return Result.ok("问题已删除", null);
    }
}
