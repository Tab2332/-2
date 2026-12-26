package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.rental.common.BizException;
import com.rental.dto.FaqSaveDTO;
import com.rental.entity.Faq;
import com.rental.mapper.FaqMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 常见问题（帮助中心）服务
 */
@Service
@RequiredArgsConstructor
public class FaqService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final FaqMapper faqMapper;
    private final CacheService cacheService;

    public List<Faq> listActive() {
        String raw = cacheService.raw(RedisKeys.FAQS);
        if (raw != null) {
            List<Faq> cached = cacheService.decode(raw, new TypeReference<List<Faq>>() {
            });
            if (cached != null) {
                return cached;
            }
        }
        List<Faq> list = faqMapper.selectList(new QueryWrapper<Faq>().eq("status", 1).orderByAsc("sort").orderByAsc("id"));
        cacheService.put(RedisKeys.FAQS, list, CACHE_TTL);
        return list;
    }

    public List<Faq> listAll() {
        return faqMapper.selectList(new QueryWrapper<Faq>().orderByAsc("sort").orderByAsc("id"));
    }

    public Faq create(FaqSaveDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        Faq faq = new Faq();
        faq.setQuestion(dto.getQuestion().trim());
        faq.setAnswer(dto.getAnswer().trim());
        faq.setSort(dto.getSort() == null ? 0 : dto.getSort());
        faq.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        faq.setCreateTime(now);
        faq.setUpdateTime(now);
        faqMapper.insert(faq);
        cacheService.evict(RedisKeys.FAQS);
        return faq;
    }

    public Faq update(Long id, FaqSaveDTO dto) {
        Faq faq = faqMapper.selectById(id);
        if (faq == null) {
            throw new BizException("问题不存在");
        }
        faq.setQuestion(dto.getQuestion().trim());
        faq.setAnswer(dto.getAnswer().trim());
        faq.setSort(dto.getSort() == null ? faq.getSort() : dto.getSort());
        faq.setStatus(dto.getStatus() == null ? faq.getStatus() : dto.getStatus());
        faq.setUpdateTime(LocalDateTime.now());
        faqMapper.updateById(faq);
        cacheService.evict(RedisKeys.FAQS);
        return faq;
    }

    public void delete(Long id) {
        Faq faq = faqMapper.selectById(id);
        if (faq == null) {
            throw new BizException("问题不存在");
        }
        faqMapper.deleteById(id);
        cacheService.evict(RedisKeys.FAQS);
    }
}
