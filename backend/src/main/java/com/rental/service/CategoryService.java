package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rental.common.BizException;
import com.rental.dto.CategorySaveDTO;
import com.rental.entity.Computer;
import com.rental.entity.ComputerCategory;
import com.rental.mapper.ComputerCategoryMapper;
import com.rental.mapper.ComputerMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 电脑分类服务
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final ComputerCategoryMapper categoryMapper;
    private final ComputerMapper computerMapper;
    private final CacheService cacheService;

    public List<CategoryVO> listWithCount() {
        List<ComputerCategory> categories = categoryMapper.selectList(new QueryWrapper<ComputerCategory>()
                .orderByAsc("sort").orderByAsc("id"));
        List<Computer> computers = computerMapper.selectList(new QueryWrapper<Computer>().select("id", "category_id"));
        Map<Long, Long> counts = new HashMap<>();
        for (Computer c : computers) {
            counts.merge(c.getCategoryId(), 1L, Long::sum);
        }
        List<CategoryVO> list = new ArrayList<>();
        for (ComputerCategory category : categories) {
            CategoryVO vo = new CategoryVO();
            BeanUtils.copyProperties(category, vo);
            vo.setComputerCount(counts.getOrDefault(category.getId(), 0L));
            list.add(vo);
        }
        return list;
    }

    public ComputerCategory create(CategorySaveDTO dto) {
        String name = dto.getName().trim();
        Long exists = categoryMapper.selectCount(new QueryWrapper<ComputerCategory>().eq("name", name));
        if (exists != null && exists > 0) {
            throw new BizException("分类名称已存在");
        }
        ComputerCategory category = new ComputerCategory();
        category.setName(name);
        category.setIcon(isBlank(dto.getIcon()) ? "💻" : dto.getIcon().trim());
        category.setDescription(dto.getDescription());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setCreateTime(LocalDateTime.now());
        categoryMapper.insert(category);
        evictComputerCaches();
        return category;
    }

    public ComputerCategory update(Long id, CategorySaveDTO dto) {
        ComputerCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException("分类不存在");
        }
        String name = dto.getName().trim();
        Long exists = categoryMapper.selectCount(new QueryWrapper<ComputerCategory>()
                .eq("name", name).ne("id", id));
        if (exists != null && exists > 0) {
            throw new BizException("分类名称已存在");
        }
        category.setName(name);
        category.setIcon(isBlank(dto.getIcon()) ? "💻" : dto.getIcon().trim());
        category.setDescription(dto.getDescription());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        categoryMapper.updateById(category);
        evictComputerCaches();
        return category;
    }

    public void delete(Long id) {
        ComputerCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException("分类不存在");
        }
        Long count = computerMapper.selectCount(new QueryWrapper<Computer>().eq("category_id", id));
        if (count != null && count > 0) {
            throw new BizException("该分类下还有 " + count + " 台电脑，请先调整电脑分类");
        }
        categoryMapper.deleteById(id);
        evictComputerCaches();
    }

    private void evictComputerCaches() {
        cacheService.evictByPattern(RedisKeys.COMPUTER_DETAIL_PATTERN);
        cacheService.evict(RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
