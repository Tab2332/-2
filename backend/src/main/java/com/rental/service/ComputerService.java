package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.rental.common.BizException;
import com.rental.common.OrderStatus;
import com.rental.common.PageResult;
import com.rental.common.TxUtils;
import com.rental.dto.ComputerSaveDTO;
import com.rental.entity.Computer;
import com.rental.entity.ComputerCategory;
import com.rental.entity.ComputerFavorite;
import com.rental.entity.ComputerStock;
import com.rental.entity.RentalOrder;
import com.rental.entity.Review;
import com.rental.entity.SysUser;
import com.rental.mapper.ComputerCategoryMapper;
import com.rental.mapper.ComputerFavoriteMapper;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.ComputerStockMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ReviewMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.HotRankService;
import com.rental.redis.RedisKeys;
import com.rental.redis.StockRedisService;
import com.rental.security.LoginUser;
import com.rental.security.UserContext;
import com.rental.vo.ComputerVO;
import com.rental.vo.HotRankVO;
import com.rental.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 电脑服务：浏览筛选、详情缓存、热门榜单、增删改查
 */
@Service
@RequiredArgsConstructor
public class ComputerService {

    private static final Duration DETAIL_TTL = Duration.ofMinutes(30);
    private static final Duration DETAIL_NULL_TTL = Duration.ofSeconds(60);
    private static final Duration HOT_TTL = Duration.ofMinutes(5);
    private static final Duration BRANDS_TTL = Duration.ofMinutes(10);
    private static final String DEFAULT_IMAGE = "/images/pc-01.svg";

    private final ComputerMapper computerMapper;
    private final ComputerStockMapper stockMapper;
    private final ComputerCategoryMapper categoryMapper;
    private final ComputerFavoriteMapper favoriteMapper;
    private final ReviewMapper reviewMapper;
    private final SysUserMapper userMapper;
    private final RentalOrderMapper orderMapper;
    private final CacheService cacheService;
    private final HotRankService hotRankService;
    private final StockRedisService stockRedisService;

    // ==================== 用户端查询 ====================

    public PageResult<ComputerVO> pagePublic(long page, long size, String keyword, Long categoryId, String brand,
                                             BigDecimal minPrice, BigDecimal maxPrice, String sort, Boolean availableOnly) {
        QueryWrapper<Computer> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("name", kw).or().like("brand", kw).or().like("model", kw)
                    .or().like("tags", kw).or().like("cpu", kw).or().like("gpu", kw));
        }
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }
        if (brand != null && !brand.trim().isEmpty()) {
            wrapper.eq("brand", brand.trim());
        }
        if (minPrice != null) {
            wrapper.ge("daily_rent", minPrice);
        }
        if (maxPrice != null) {
            wrapper.le("daily_rent", maxPrice);
        }
        if (Boolean.TRUE.equals(availableOnly)) {
            wrapper.inSql("id", "SELECT computer_id FROM computer_stock WHERE available > 0");
        }
        applySort(wrapper, sort);
        Page<Computer> result = computerMapper.selectPage(new Page<>(page, Math.min(size, 60)), wrapper);
        List<ComputerVO> records = buildVOs(result.getRecords(), true, true);
        return PageResult.of(records, result.getTotal(), page, size);
    }

    private void applySort(QueryWrapper<Computer> wrapper, String sort) {
        String s = sort == null ? "" : sort;
        switch (s) {
            case "priceAsc":
                wrapper.orderByAsc("daily_rent").orderByDesc("id");
                break;
            case "priceDesc":
                wrapper.orderByDesc("daily_rent").orderByDesc("id");
                break;
            case "hot":
                wrapper.orderByDesc("rent_count").orderByDesc("id");
                break;
            case "rating":
                wrapper.orderByDesc("rating").orderByDesc("review_count").orderByDesc("id");
                break;
            case "newest":
                wrapper.orderByDesc("create_time").orderByDesc("id");
                break;
            default:
                wrapper.orderByDesc("rent_count").orderByDesc("rating").orderByDesc("id");
        }
    }

    /**
     * 电脑详情：优先读 Redis 缓存；不存在的 ID 缓存空值 60 秒防止缓存穿透；收藏状态按当前用户实时补充，不进入缓存
     * Cache-Aside（旁路缓存）：先读缓存，未命中查库并回写；写缓存时 TTL 加 0–5 分钟随机抖动，避免同一批热点 key 同时过期（防击穿）；
     * 详情中的收藏状态和实时库存不写进缓存，返回前动态补充
     */
    public ComputerVO getPublicDetail(Long id) {
        String key = RedisKeys.computerDetail(id);
        String raw = cacheService.raw(key);
        ComputerVO vo = null;
        if (raw != null) {
            if (cacheService.isNullMark(raw)) {
                throw new BizException(404, "该电脑不存在或已下架");
            }
            vo = cacheService.decode(raw, ComputerVO.class);
        }
        if (vo == null) {
            Computer computer = computerMapper.selectById(id);
            if (computer == null || computer.getStatus() == null || computer.getStatus() != 1) {
                cacheService.putNull(key, DETAIL_NULL_TTL);
                throw new BizException(404, "该电脑不存在或已下架");
            }
            ComputerStock stock = stockMapper.selectOne(new QueryWrapper<ComputerStock>().eq("computer_id", id));
            ComputerCategory category = categoryMapper.selectById(computer.getCategoryId());
            vo = toVO(computer, category, stock, null);
            computerMapper.incrementViewCount(id);
            vo.setViewCount((vo.getViewCount() == null ? 0 : vo.getViewCount()) + 1);
            vo.setReviews(loadReviews(id));
            vo.setFavorited(null);
            long ttlSeconds = DETAIL_TTL.getSeconds() + ThreadLocalRandom.current().nextInt(300);
            cacheService.put(key, vo, Duration.ofSeconds(ttlSeconds));
        }
        // 库存以 Redis 实时库存为准，避免详情缓存命中后展示过期的可租数量
        applyLiveStock(vo);
        vo.setFavorited(isFavorited(id));
        return vo;
    }

    private void applyLiveStock(ComputerVO vo) {
        int available = stockRedisService.getAvailable(vo.getId());
        vo.setAvailableStock(available);
        if (vo.getTotalStock() != null) {
            vo.setRentedStock(Math.max(0, vo.getTotalStock() - available));
        }
    }

    private void applyLiveStock(List<ComputerVO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> ids = list.stream().map(ComputerVO::getId).filter(id -> id != null).collect(Collectors.toList());
        Map<Long, Integer> stockMap = stockRedisService.getAvailableBatch(ids);
        for (ComputerVO vo : list) {
            Integer available = stockMap.get(vo.getId());
            if (available == null) {
                continue;
            }
            vo.setAvailableStock(available);
            if (vo.getTotalStock() != null) {
                vo.setRentedStock(Math.max(0, vo.getTotalStock() - available));
            }
        }
    }

    private List<ReviewVO> loadReviews(Long computerId) {
        List<Review> reviews = reviewMapper.selectList(new QueryWrapper<Review>()
                .eq("computer_id", computerId).orderByDesc("create_time").last("LIMIT 30"));
        return toReviewVOs(reviews);
    }

    private List<ReviewVO> toReviewVOs(List<Review> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = reviews.stream().map(Review::getUserId).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userMap.put(u.getId(), u);
            }
        }
        List<ReviewVO> list = new ArrayList<>();
        for (Review r : reviews) {
            ReviewVO vo = new ReviewVO();
            BeanUtils.copyProperties(r, vo);
            SysUser u = userMap.get(r.getUserId());
            if (u != null) {
                vo.setUsername(u.getUsername());
                vo.setNickname(u.getNickname());
                vo.setAvatar(u.getAvatar());
            }
            list.add(vo);
        }
        return list;
    }

    private boolean isFavorited(Long computerId) {
        LoginUser user = UserContext.get();
        if (user == null) {
            return false;
        }
        Long count = favoriteMapper.selectCount(new QueryWrapper<ComputerFavorite>()
                .eq("user_id", user.getUserId()).eq("computer_id", computerId));
        return count != null && count > 0;
    }

    /**
     * 热门电脑列表（首页/侧栏使用），缓存 5 分钟
     */
    public List<ComputerVO> getHotList() {
        String raw = cacheService.raw(RedisKeys.COMPUTER_HOT);
        List<ComputerVO> list = null;
        if (raw != null) {
            list = cacheService.decode(raw, new TypeReference<List<ComputerVO>>() {
            });
        }
        if (list == null) {
            list = buildHotList();
            cacheService.put(RedisKeys.COMPUTER_HOT, list, HOT_TTL);
        }
        applyLiveStock(list);
        applyFavorites(list);
        return list;
    }

    private List<ComputerVO> buildHotList() {
        List<Long> orderedIds = new ArrayList<>();
        if (!hotRankService.isEmpty()) {
            for (HotRankService.RankItem item : hotRankService.top(12)) {
                orderedIds.add(item.getComputerId());
            }
        }
        Map<Long, Computer> byId = new LinkedHashMap<>();
        if (!orderedIds.isEmpty()) {
            for (Computer c : computerMapper.selectBatchIds(orderedIds)) {
                if (c.getStatus() != null && c.getStatus() == 1) {
                    byId.put(c.getId(), c);
                }
            }
        }
        List<Long> finalIds = new ArrayList<>();
        for (Long id : orderedIds) {
            if (byId.containsKey(id)) {
                finalIds.add(id);
            }
        }
        if (finalIds.size() < 8) {
            List<Computer> more = computerMapper.selectList(new QueryWrapper<Computer>()
                    .eq("status", 1).orderByDesc("rent_count").orderByDesc("rating").last("LIMIT 20"));
            for (Computer c : more) {
                if (finalIds.size() >= 8) {
                    break;
                }
                if (!finalIds.contains(c.getId())) {
                    byId.put(c.getId(), c);
                    finalIds.add(c.getId());
                }
            }
        }
        List<Computer> ordered = new ArrayList<>();
        for (Long id : finalIds) {
            Computer c = byId.get(id);
            if (c != null) {
                ordered.add(c);
            }
        }
        return buildVOs(ordered, true, false);
    }

    private void applyFavorites(List<ComputerVO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        LoginUser user = UserContext.get();
        Set<Long> favoriteIds = new HashSet<>();
        if (user != null) {
            List<Long> ids = list.stream().map(ComputerVO::getId).collect(Collectors.toList());
            List<ComputerFavorite> favorites = favoriteMapper.selectList(new QueryWrapper<ComputerFavorite>()
                    .eq("user_id", user.getUserId()).in("computer_id", ids));
            for (ComputerFavorite f : favorites) {
                favoriteIds.add(f.getComputerId());
            }
        }
        for (ComputerVO vo : list) {
            vo.setFavorited(favoriteIds.contains(vo.getId()));
        }
    }

    /**
     * 热门租赁排行榜：直接读取 Redis ZSet
     */
    public List<HotRankVO> getHotRank(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 20));
        if (hotRankService.isEmpty()) {
            List<Computer> all = computerMapper.selectList(new QueryWrapper<Computer>().gt("rent_count", 0));
            hotRankService.rebuild(all);
        }
        List<HotRankService.RankItem> items = hotRankService.top(safeLimit * 2);
        List<HotRankVO> result = new ArrayList<>();
        if (items.isEmpty()) {
            // 还没有成功租赁记录时，回退为按数据库累计租赁次数排序
            List<Computer> fallback = computerMapper.selectList(new QueryWrapper<Computer>()
                    .eq("status", 1).orderByDesc("rent_count").orderByDesc("rating").last("LIMIT " + safeLimit));
            if (fallback.isEmpty()) {
                return result;
            }
            Map<Long, ComputerCategory> categories = loadCategories(fallback);
            Map<Long, ComputerStock> stocks = loadStocks(idsOf(fallback));
            int rank = 0;
            for (Computer c : fallback) {
                HotRankVO vo = toHotRankVO(c, categories.get(c.getCategoryId()), stocks.get(c.getId()));
                vo.setRank(++rank);
                vo.setScore(c.getRentCount() == null ? 0L : c.getRentCount().longValue());
                result.add(vo);
            }
            return result;
        }
        List<Long> ids = items.stream().map(HotRankService.RankItem::getComputerId).collect(Collectors.toList());
        Map<Long, Computer> computerMap = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Computer c : computerMapper.selectBatchIds(ids)) {
                computerMap.put(c.getId(), c);
            }
        }
        List<Computer> valid = new ArrayList<>();
        for (Long id : ids) {
            Computer c = computerMap.get(id);
            if (c != null && c.getStatus() != null && c.getStatus() == 1) {
                valid.add(c);
            }
        }
        Map<Long, ComputerCategory> categories = loadCategories(valid);
        Map<Long, ComputerStock> stocks = loadStocks(idsOf(valid));
        Map<Long, Long> scoreMap = items.stream().collect(Collectors.toMap(HotRankService.RankItem::getComputerId, HotRankService.RankItem::getScore, (a, b) -> a));
        int rank = 0;
        for (Computer c : valid) {
            if (result.size() >= safeLimit) {
                break;
            }
            HotRankVO vo = toHotRankVO(c, categories.get(c.getCategoryId()), stocks.get(c.getId()));
            vo.setRank(++rank);
            vo.setScore(scoreMap.getOrDefault(c.getId(), 0L));
            result.add(vo);
        }
        return result;
    }

    private HotRankVO toHotRankVO(Computer c, ComputerCategory category, ComputerStock stock) {
        HotRankVO vo = new HotRankVO();
        vo.setComputerId(c.getId());
        vo.setName(c.getName());
        vo.setBrand(c.getBrand());
        vo.setImage(c.getImage());
        vo.setCategoryName(category == null ? "" : category.getName());
        vo.setDailyRent(c.getDailyRent());
        vo.setDeposit(c.getDeposit());
        vo.setRating(c.getRating());
        vo.setRentCount(c.getRentCount());
        vo.setAvailableStock(stock == null ? 0 : stock.getAvailable());
        return vo;
    }

    public List<String> getBrands() {
        String raw = cacheService.raw(RedisKeys.COMPUTER_BRANDS);
        if (raw != null) {
            List<String> cached = cacheService.decode(raw, new TypeReference<List<String>>() {
            });
            if (cached != null) {
                return cached;
            }
        }
        List<String> brands = computerMapper.selectBrands();
        if (brands == null) {
            brands = new ArrayList<>();
        }
        cacheService.put(RedisKeys.COMPUTER_BRANDS, brands, BRANDS_TTL);
        return brands;
    }

    /**
     * 我的收藏列表（按收藏时间倒序）
     */
    public List<ComputerVO> listFavoriteComputers(Long userId) {
        List<ComputerFavorite> favorites = favoriteMapper.selectList(new QueryWrapper<ComputerFavorite>()
                .eq("user_id", userId).orderByDesc("create_time"));
        if (favorites.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = favorites.stream().map(ComputerFavorite::getComputerId).collect(Collectors.toList());
        Map<Long, Computer> map = new HashMap<>();
        for (Computer c : computerMapper.selectBatchIds(ids)) {
            map.put(c.getId(), c);
        }
        List<Computer> ordered = new ArrayList<>();
        for (Long id : ids) {
            Computer c = map.get(id);
            if (c != null && c.getStatus() != null && c.getStatus() == 1) {
                ordered.add(c);
            }
        }
        List<ComputerVO> vos = buildVOs(ordered, true, false);
        for (ComputerVO vo : vos) {
            vo.setFavorited(true);
        }
        return vos;
    }

    // ==================== VO 组装 ====================

    private List<ComputerVO> buildVOs(List<Computer> computers, boolean withStock, boolean withFavorite) {
        if (computers == null || computers.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, ComputerCategory> categories = loadCategories(computers);
        Map<Long, ComputerStock> stocks = withStock ? loadStocks(idsOf(computers)) : Collections.<Long, ComputerStock>emptyMap();
        Set<Long> favoriteIds = new HashSet<>();
        LoginUser user = UserContext.get();
        if (withFavorite && user != null) {
            List<ComputerFavorite> favorites = favoriteMapper.selectList(new QueryWrapper<ComputerFavorite>()
                    .eq("user_id", user.getUserId()).in("computer_id", idsOf(computers)));
            for (ComputerFavorite f : favorites) {
                favoriteIds.add(f.getComputerId());
            }
        }
        List<ComputerVO> list = new ArrayList<>();
        for (Computer c : computers) {
            ComputerVO vo = toVO(c, categories.get(c.getCategoryId()), stocks.get(c.getId()), favoriteIds.contains(c.getId()));
            list.add(vo);
        }
        return list;
    }

    private ComputerVO toVO(Computer c, ComputerCategory category, ComputerStock stock, Boolean favorited) {
        ComputerVO vo = new ComputerVO();
        BeanUtils.copyProperties(c, vo);
        if (category != null) {
            vo.setCategoryName(category.getName());
            vo.setCategoryIcon(category.getIcon());
        }
        if (stock != null) {
            vo.setTotalStock(stock.getTotal());
            vo.setAvailableStock(stock.getAvailable());
            vo.setRentedStock(stock.getRented());
        }
        if (c.getTags() != null && !c.getTags().trim().isEmpty()) {
            List<String> tagList = Arrays.stream(c.getTags().split("[,，]"))
                    .map(String::trim).filter(t -> !t.isEmpty()).collect(Collectors.toList());
            vo.setTagList(tagList);
        } else {
            vo.setTagList(new ArrayList<>());
        }
        vo.setFavorited(Boolean.TRUE.equals(favorited));
        return vo;
    }

    private Map<Long, ComputerCategory> loadCategories(List<Computer> computers) {
        Set<Long> categoryIds = computers.stream().map(Computer::getCategoryId).filter(id -> id != null).collect(Collectors.toSet());
        Map<Long, ComputerCategory> map = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            for (ComputerCategory category : categoryMapper.selectBatchIds(categoryIds)) {
                map.put(category.getId(), category);
            }
        }
        return map;
    }

    private List<Long> idsOf(List<Computer> computers) {
        return computers.stream().map(Computer::getId).collect(Collectors.toList());
    }

    private Map<Long, ComputerStock> loadStocks(List<Long> computerIds) {
        Map<Long, ComputerStock> map = new HashMap<>();
        if (computerIds == null || computerIds.isEmpty()) {
            return map;
        }
        for (ComputerStock stock : stockMapper.selectList(new QueryWrapper<ComputerStock>().in("computer_id", computerIds))) {
            map.put(stock.getComputerId(), stock);
        }
        return map;
    }

    // ==================== 管理端 ====================

    public PageResult<ComputerVO> pageAdmin(long page, long size, String keyword, Long categoryId, Integer status) {
        QueryWrapper<Computer> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("name", kw).or().like("brand", kw).or().like("model", kw));
        }
        if (categoryId != null) {
            wrapper.eq("category_id", categoryId);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("id");
        Page<Computer> result = computerMapper.selectPage(new Page<>(page, Math.min(size, 60)), wrapper);
        List<ComputerVO> records = buildVOs(result.getRecords(), true, false);
        return PageResult.of(records, result.getTotal(), page, size);
    }

    public ComputerVO getAdminDetail(Long id) {
        Computer c = computerMapper.selectById(id);
        if (c == null) {
            throw new BizException("电脑不存在");
        }
        ComputerStock stock = stockMapper.selectOne(new QueryWrapper<ComputerStock>().eq("computer_id", id));
        ComputerCategory category = categoryMapper.selectById(c.getCategoryId());
        return toVO(c, category, stock, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public Computer create(ComputerSaveDTO dto) {
        ComputerCategory category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BizException("所选分类不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        Computer c = new Computer();
        applyDto(c, dto);
        c.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        c.setRentCount(0);
        c.setViewCount(0);
        c.setRating(new BigDecimal("5.0"));
        c.setReviewCount(0);
        c.setCreateTime(now);
        c.setUpdateTime(now);
        computerMapper.insert(c);

        ComputerStock stock = new ComputerStock();
        stock.setComputerId(c.getId());
        stock.setTotal(dto.getTotalStock());
        stock.setAvailable(dto.getTotalStock());
        stock.setRented(0);
        stock.setUpdateTime(now);
        stockMapper.insert(stock);

        Long id = c.getId();
        TxUtils.afterCommit(() -> {
            cacheService.evict(RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS, RedisKeys.STATS_DASHBOARD);
            stockRedisService.reset(id);
        });
        return c;
    }

    @Transactional(rollbackFor = Exception.class)
    public Computer update(Long id, ComputerSaveDTO dto) {
        // 事务内第一条 SQL 先锁定库存行：与下单、审核、取消、归还等同样会修改该行的并发事务串行化，
        // 之后的普通查询基于加锁后建立的快照，能读到最新已提交的订单占用情况
        // SELECT ... FOR UPDATE 行锁：与下单、取消、归还等会改库存行的事务串行化，
        // 避免“按旧数据算出可用库存再覆盖写回”造成已被订单占用的库存被重复放出
        ComputerStock stock = stockMapper.lockByComputerId(id);
        Computer c = computerMapper.selectById(id);
        if (c == null) {
            throw new BizException("电脑不存在");
        }
        ComputerCategory category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BizException("所选分类不存在");
        }
        int rented = stock == null || stock.getRented() == null ? 0 : stock.getRented();
        // 待支付、待审核订单在下单时已扣减可租库存但尚未计入已租出数量，调整总库存时必须为它们保留名额
        Long reservedCount = orderMapper.selectCount(new QueryWrapper<RentalOrder>()
                .eq("computer_id", id)
                .in("status", OrderStatus.PENDING_PAY, OrderStatus.PENDING_REVIEW));
        int reserved = reservedCount == null ? 0 : reservedCount.intValue();
        int occupied = rented + reserved;
        if (dto.getTotalStock() < occupied) {
            if (reserved > 0) {
                throw new BizException("总库存不能小于已租出与待交付占用的数量（已租出 " + rented
                        + " 台，待支付/待审核订单占用 " + reserved + " 台，共 " + occupied + " 台）");
            }
            throw new BizException("总库存不能小于当前已租出数量（" + rented + " 台）");
        }
        int available = dto.getTotalStock() - occupied;
        if (stock == null) {
            stock = new ComputerStock();
            stock.setComputerId(id);
            stock.setRented(0);
        }
        stock.setTotal(dto.getTotalStock());
        stock.setAvailable(available);
        stock.setUpdateTime(LocalDateTime.now());
        if (stock.getId() == null) {
            stockMapper.insert(stock);
        } else {
            stockMapper.updateById(stock);
        }

        applyDto(c, dto);
        if (dto.getStatus() != null) {
            c.setStatus(dto.getStatus());
        }
        c.setUpdateTime(LocalDateTime.now());
        computerMapper.updateById(c);

        TxUtils.afterCommit(() -> {
            cacheService.evict(RedisKeys.computerDetail(id), RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS);
            stockRedisService.reset(id);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
        return c;
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态参数不正确");
        }
        Computer c = computerMapper.selectById(id);
        if (c == null) {
            throw new BizException("电脑不存在");
        }
        Computer update = new Computer();
        update.setId(id);
        update.setStatus(status);
        update.setUpdateTime(LocalDateTime.now());
        computerMapper.updateById(update);
        TxUtils.afterCommit(() -> {
            cacheService.evict(RedisKeys.computerDetail(id), RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Computer c = computerMapper.selectById(id);
        if (c == null) {
            throw new BizException("电脑不存在");
        }
        Long orderCount = orderMapper.selectCount(new QueryWrapper<RentalOrder>().eq("computer_id", id));
        if (orderCount != null && orderCount > 0) {
            throw new BizException("该电脑存在 " + orderCount + " 条租赁订单记录，无法删除，请改为下架");
        }
        stockMapper.delete(new QueryWrapper<ComputerStock>().eq("computer_id", id));
        favoriteMapper.delete(new QueryWrapper<ComputerFavorite>().eq("computer_id", id));
        computerMapper.deleteById(id);
        TxUtils.afterCommit(() -> {
            hotRankService.remove(id);
            stockRedisService.reset(id);
            cacheService.evict(RedisKeys.computerDetail(id), RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS);
            cacheService.evict(RedisKeys.STATS_DASHBOARD);
        });
    }

    private void applyDto(Computer c, ComputerSaveDTO dto) {
        c.setName(dto.getName().trim());
        c.setBrand(dto.getBrand().trim());
        c.setModel(trimToNull(dto.getModel()));
        c.setCategoryId(dto.getCategoryId());
        c.setCpu(trimToNull(dto.getCpu()));
        c.setGpu(trimToNull(dto.getGpu()));
        c.setRam(trimToNull(dto.getRam()));
        c.setStorage(trimToNull(dto.getStorage()));
        c.setScreen(trimToNull(dto.getScreen()));
        c.setOs(trimToNull(dto.getOs()));
        c.setDescription(dto.getDescription());
        c.setImage(isBlank(dto.getImage()) ? DEFAULT_IMAGE : dto.getImage().trim());
        c.setDailyRent(dto.getDailyRent());
        c.setDeposit(dto.getDeposit());
        c.setOriginalPrice(dto.getOriginalPrice());
        c.setTags(trimToNull(dto.getTags()));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
