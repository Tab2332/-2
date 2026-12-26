package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.rental.common.BizException;
import com.rental.dto.AnnouncementSaveDTO;
import com.rental.entity.Announcement;
import com.rental.mapper.AnnouncementMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 系统公告服务：发布中的公告列表缓存到 Redis（10 分钟），增删改后主动失效
 */
@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final AnnouncementMapper announcementMapper;
    private final CacheService cacheService;

    public List<Announcement> listActive() {
        String raw = cacheService.raw(RedisKeys.ANNOUNCEMENTS);
        if (raw != null) {
            List<Announcement> cached = cacheService.decode(raw, new TypeReference<List<Announcement>>() {
            });
            if (cached != null) {
                return cached;
            }
        }
        List<Announcement> list = announcementMapper.selectList(new QueryWrapper<Announcement>()
                .eq("status", 1).orderByDesc("pinned").orderByDesc("create_time"));
        cacheService.put(RedisKeys.ANNOUNCEMENTS, list, CACHE_TTL);
        return list;
    }

    public List<Announcement> listAll() {
        return announcementMapper.selectList(new QueryWrapper<Announcement>()
                .orderByDesc("pinned").orderByDesc("create_time"));
    }

    public Announcement create(AnnouncementSaveDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        Announcement a = new Announcement();
        a.setTitle(dto.getTitle().trim());
        a.setContent(dto.getContent().trim());
        a.setPinned(dto.getPinned() == null ? 0 : dto.getPinned());
        a.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        a.setViewCount(0);
        a.setCreateTime(now);
        a.setUpdateTime(now);
        announcementMapper.insert(a);
        cacheService.evict(RedisKeys.ANNOUNCEMENTS);
        return a;
    }

    public Announcement update(Long id, AnnouncementSaveDTO dto) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) {
            throw new BizException("公告不存在");
        }
        a.setTitle(dto.getTitle().trim());
        a.setContent(dto.getContent().trim());
        a.setPinned(dto.getPinned() == null ? 0 : dto.getPinned());
        a.setStatus(dto.getStatus() == null ? a.getStatus() : dto.getStatus());
        a.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(a);
        cacheService.evict(RedisKeys.ANNOUNCEMENTS);
        return a;
    }

    public void delete(Long id) {
        Announcement a = announcementMapper.selectById(id);
        if (a == null) {
            throw new BizException("公告不存在");
        }
        announcementMapper.deleteById(id);
        cacheService.evict(RedisKeys.ANNOUNCEMENTS);
    }
}
