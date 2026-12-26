package com.rental.controller.admin;

import com.rental.security.AdminOnly;
import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.MessageDTO;
import com.rental.security.UserContext;
import com.rental.service.TicketService;
import com.rental.vo.TicketVO;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@AdminOnly
@RestController
@RequestMapping("/api/admin/tickets")
@RequiredArgsConstructor
@Validated
public class AdminTicketController {

    private final TicketService ticketService;

    @GetMapping
    public Result<PageResult<TicketVO>> list(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) Integer type,
                                             @RequestParam(required = false) String keyword) {
        return Result.ok(ticketService.pageAdmin(page, size, status, type, keyword));
    }

    @GetMapping("/{id}")
    public Result<TicketVO> detail(@PathVariable Long id) {
        return Result.ok(ticketService.getDetailForAdmin(id));
    }

    @PostMapping("/{id}/messages")
    public Result<TicketVO> reply(@PathVariable Long id, @Valid @RequestBody MessageDTO dto) {
        return Result.ok("回复已发送", ticketService.adminReply(id, UserContext.require(), dto.getContent()));
    }

    @PostMapping("/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        ticketService.closeByAdmin(id);
        return Result.ok("工单已关闭", null);
    }
}
