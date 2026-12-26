package com.rental.controller;

import com.rental.common.PageResult;
import com.rental.common.Result;
import com.rental.dto.MessageDTO;
import com.rental.dto.TicketCreateDTO;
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

@RestController
@RequestMapping("/api/service")
@RequiredArgsConstructor
@Validated
public class ServiceController {

    private final TicketService ticketService;

    @GetMapping("/tickets")
    public Result<PageResult<TicketVO>> myTickets(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(ticketService.pageMyTickets(UserContext.getUserId(), page, size, status));
    }

    @PostMapping("/tickets")
    public Result<TicketVO> create(@Valid @RequestBody TicketCreateDTO dto) {
        return Result.ok("工单已提交，客服会尽快回复", ticketService.createTicket(UserContext.getUserId(), dto));
    }

    @GetMapping("/tickets/{id}")
    public Result<TicketVO> detail(@PathVariable Long id) {
        return Result.ok(ticketService.getDetailForUser(id, UserContext.getUserId()));
    }

    @PostMapping("/tickets/{id}/messages")
    public Result<TicketVO> reply(@PathVariable Long id, @Valid @RequestBody MessageDTO dto) {
        return Result.ok(ticketService.userReply(id, UserContext.getUserId(), dto.getContent()));
    }

    @PostMapping("/tickets/{id}/close")
    public Result<Void> close(@PathVariable Long id) {
        ticketService.closeByUser(id, UserContext.getUserId());
        return Result.ok("工单已关闭", null);
    }
}
