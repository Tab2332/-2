package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rental.common.BizException;
import com.rental.common.Dicts;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.TicketCreateDTO;
import com.rental.entity.RentalOrder;
import com.rental.entity.ServiceMessage;
import com.rental.entity.ServiceTicket;
import com.rental.entity.SysUser;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ServiceMessageMapper;
import com.rental.mapper.ServiceTicketMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.security.LoginUser;
import com.rental.vo.ServiceMessageVO;
import com.rental.vo.TicketVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 客户服务工单：用户提交咨询/报修/投诉/建议，客服与用户以消息形式多轮沟通
 * 工单状态：0待处理（最后一条是用户消息） 1已回复（最后一条是客服消息） 2已关闭
 */
@Service
@RequiredArgsConstructor
public class TicketService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String SUPPORT_NAME = "客服中心";
    private static final String SUPPORT_AVATAR = "headset";

    private final ServiceTicketMapper ticketMapper;
    private final ServiceMessageMapper messageMapper;
    private final RentalOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final CacheService cacheService;

    public String nextTicketNo() {
        String day = LocalDate.now().format(DAY);
        long seq = cacheService.incrementSeq(RedisKeys.seqTicket(day), Duration.ofDays(2));
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return "TK" + day + String.format("%05d", seq) + random;
    }

    // ==================== 用户侧 ====================

    @Transactional(rollbackFor = Exception.class)
    public TicketVO createTicket(Long userId, TicketCreateDTO dto) {
        String orderNo = null;
        if (dto.getOrderId() != null) {
            RentalOrder order = orderMapper.selectById(dto.getOrderId());
            if (order == null || !order.getUserId().equals(userId)) {
                throw new BizException("关联的订单不存在");
            }
            orderNo = order.getOrderNo();
        }
        LocalDateTime now = LocalDateTime.now();
        String content = dto.getContent().trim();
        ServiceTicket ticket = new ServiceTicket();
        ticket.setTicketNo(nextTicketNo());
        ticket.setUserId(userId);
        ticket.setOrderId(dto.getOrderId());
        ticket.setOrderNo(orderNo);
        ticket.setType(dto.getType());
        ticket.setTitle(dto.getTitle().trim());
        ticket.setStatus(0);
        ticket.setLastMessage(summary(content));
        ticket.setLastTime(now);
        ticket.setCreateTime(now);
        ticket.setUpdateTime(now);
        ticketMapper.insert(ticket);

        insertMessage(ticket.getId(), 1, userId, content, now);
        evictStats();
        return buildDetail(ticketMapper.selectById(ticket.getId()));
    }

    public PageResult<TicketVO> pageMyTickets(Long userId, long page, long size, Integer status) {
        QueryWrapper<ServiceTicket> wrapper = new QueryWrapper<ServiceTicket>().eq("user_id", userId);
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("last_time").orderByDesc("id");
        Page<ServiceTicket> result = ticketMapper.selectPage(new Page<>(page, Math.min(size, 50)), wrapper);
        SysUser user = userMapper.selectById(userId);
        List<TicketVO> records = new ArrayList<>();
        for (ServiceTicket t : result.getRecords()) {
            records.add(toVO(t, user, false));
        }
        return PageResult.of(records, result.getTotal(), page, size);
    }

    public TicketVO getDetailForUser(Long ticketId, Long userId) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        if (!ticket.getUserId().equals(userId)) {
            throw new BizException(403, "无权查看该工单");
        }
        return buildDetail(ticket);
    }

    public TicketVO getDetailForAdmin(Long ticketId) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        return buildDetail(ticket);
    }

    /**
     * 用户回复工单
     * “条件更新状态 + 插入消息”放在同一个事务里：先按旧状态更新工单（状态回到 0 待处理），
     * 若期间工单已被客服关闭导致影响行数为 0，就抛异常回滚，不会出现“消息写进去了但工单已关闭”的不一致
     */
    @Transactional(rollbackFor = Exception.class)
    public TicketVO userReply(Long ticketId, Long userId, String content) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        if (!ticket.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该工单");
        }
        if (ticket.getStatus() != null && ticket.getStatus() == 2) {
            throw new BizException("工单已关闭，如需继续咨询请新建工单");
        }
        LocalDateTime now = LocalDateTime.now();
        String text = content.trim();
        // 先按旧状态条件更新工单：若期间被客服关闭，影响行数为 0，事务回滚，不会把消息写进已关闭的工单
        int updated = ticketMapper.update(null, new UpdateWrapper<ServiceTicket>().eq("id", ticketId).eq("status", ticket.getStatus())
                .set("status", 0).set("last_message", summary(text)).set("last_time", now).set("update_time", now));
        if (updated == 0) {
            throw new BizException("工单状态已变化，请刷新后重试");
        }
        insertMessage(ticketId, 1, userId, text, now);
        return buildDetail(ticketMapper.selectById(ticketId));
    }

    public void closeByUser(Long ticketId, Long userId) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        if (!ticket.getUserId().equals(userId)) {
            throw new BizException(403, "无权操作该工单");
        }
        close(ticket);
    }

    // ==================== 管理端 ====================

    public PageResult<TicketVO> pageAdmin(long page, long size, Integer status, Integer type, String keyword) {
        QueryWrapper<ServiceTicket> wrapper = new QueryWrapper<>();
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (type != null) {
            wrapper.eq("type", type);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("ticket_no", kw).or().like("title", kw).or().like("last_message", kw));
        }
        wrapper.orderByAsc("status").orderByDesc("last_time").orderByDesc("id");
        Page<ServiceTicket> result = ticketMapper.selectPage(new Page<>(page, Math.min(size, 100)), wrapper);
        List<ServiceTicket> records = result.getRecords();
        Map<Long, SysUser> userMap = new HashMap<>();
        Set<Long> userIds = records.stream().map(ServiceTicket::getUserId).collect(Collectors.toSet());
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u);
            }
        }
        List<TicketVO> vos = new ArrayList<>();
        for (ServiceTicket t : records) {
            vos.add(toVO(t, userMap.get(t.getUserId()), false));
        }
        return PageResult.of(vos, result.getTotal(), page, size);
    }

    /**
     * 客服回复工单：状态置为 1 已回复
     * 用 ne("status", 2) 作为更新条件，与“关闭工单”并发时只有一方成功，关闭后的工单不会再被追加消息
     */
    @Transactional(rollbackFor = Exception.class)
    public TicketVO adminReply(Long ticketId, LoginUser admin, String content) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        if (ticket.getStatus() != null && ticket.getStatus() == 2) {
            throw new BizException("工单已关闭，无法回复");
        }
        LocalDateTime now = LocalDateTime.now();
        String text = content.trim();
        // 条件更新保证与"关闭工单"并发时不会向已关闭工单追加消息
        int updated = ticketMapper.update(null, new UpdateWrapper<ServiceTicket>().eq("id", ticketId).ne("status", 2)
                .set("status", 1).set("last_message", summary(text)).set("last_time", now).set("update_time", now));
        if (updated == 0) {
            throw new BizException("工单已关闭，无法回复");
        }
        insertMessage(ticketId, 2, admin.getUserId(), text, now);
        return buildDetail(ticketMapper.selectById(ticketId));
    }

    public void closeByAdmin(Long ticketId) {
        ServiceTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BizException("工单不存在");
        }
        close(ticket);
    }

    private void close(ServiceTicket ticket) {
        if (ticket.getStatus() != null && ticket.getStatus() == 2) {
            return;
        }
        ticketMapper.update(null, new UpdateWrapper<ServiceTicket>().eq("id", ticket.getId())
                .set("status", 2).set("update_time", LocalDateTime.now()));
        evictStats();
    }

    // ==================== 内部方法 ====================

    private void insertMessage(Long ticketId, int senderType, Long senderId, String content, LocalDateTime time) {
        ServiceMessage message = new ServiceMessage();
        message.setTicketId(ticketId);
        message.setSenderType(senderType);
        message.setSenderId(senderId);
        message.setContent(content);
        message.setCreateTime(time);
        messageMapper.insert(message);
    }

    private TicketVO buildDetail(ServiceTicket ticket) {
        SysUser user = userMapper.selectById(ticket.getUserId());
        TicketVO vo = toVO(ticket, user, true);
        List<ServiceMessage> messages = messageMapper.selectList(new QueryWrapper<ServiceMessage>()
                .eq("ticket_id", ticket.getId()).orderByAsc("create_time").orderByAsc("id"));
        List<ServiceMessageVO> messageVOs = new ArrayList<>();
        for (ServiceMessage m : messages) {
            ServiceMessageVO mvo = new ServiceMessageVO();
            BeanUtils.copyProperties(m, mvo);
            if (m.getSenderType() != null && m.getSenderType() == 2) {
                mvo.setSenderName(SUPPORT_NAME);
                mvo.setSenderAvatar(SUPPORT_AVATAR);
            } else if (user != null) {
                mvo.setSenderName(user.getNickname() != null && !user.getNickname().isEmpty() ? user.getNickname() : user.getUsername());
                mvo.setSenderAvatar(user.getAvatar());
            } else {
                mvo.setSenderName("用户");
            }
            messageVOs.add(mvo);
        }
        vo.setMessages(messageVOs);
        vo.setMessageCount(messageVOs.size());
        return vo;
    }

    private TicketVO toVO(ServiceTicket t, SysUser user, boolean withMessages) {
        TicketVO vo = new TicketVO();
        BeanUtils.copyProperties(t, vo);
        vo.setTypeText(Dicts.ticketTypeLabel(t.getType()));
        vo.setStatusText(Dicts.ticketStatusLabel(t.getStatus()));
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        if (!withMessages) {
            vo.setMessages(null);
        }
        return vo;
    }

    private String summary(String content) {
        if (content == null) {
            return null;
        }
        String oneLine = content.replaceAll("\\s+", " ").trim();
        return oneLine.length() > 120 ? oneLine.substring(0, 120) + "…" : oneLine;
    }

    private void evictStats() {
        TxUtils.afterCommit(() -> cacheService.evict(RedisKeys.STATS_DASHBOARD));
    }
}
