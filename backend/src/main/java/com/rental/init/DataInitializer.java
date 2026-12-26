package com.rental.init;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.rental.common.Dicts;
import com.rental.common.OrderStatus;
import com.rental.entity.Announcement;
import com.rental.entity.Computer;
import com.rental.entity.ComputerCategory;
import com.rental.entity.ComputerFavorite;
import com.rental.entity.ComputerStock;
import com.rental.entity.Faq;
import com.rental.entity.MaintenanceRecord;
import com.rental.entity.PaymentRecord;
import com.rental.entity.RentalOrder;
import com.rental.entity.ReturnRecord;
import com.rental.entity.Review;
import com.rental.entity.ServiceMessage;
import com.rental.entity.ServiceTicket;
import com.rental.entity.SysUser;
import com.rental.mapper.AnnouncementMapper;
import com.rental.mapper.ComputerCategoryMapper;
import com.rental.mapper.ComputerFavoriteMapper;
import com.rental.mapper.ComputerMapper;
import com.rental.mapper.ComputerStockMapper;
import com.rental.mapper.FaqMapper;
import com.rental.mapper.MaintenanceRecordMapper;
import com.rental.mapper.PaymentRecordMapper;
import com.rental.mapper.RentalOrderMapper;
import com.rental.mapper.ReturnRecordMapper;
import com.rental.mapper.ReviewMapper;
import com.rental.mapper.ServiceMessageMapper;
import com.rental.mapper.ServiceTicketMapper;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.HotRankService;
import com.rental.redis.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 首次启动时写入演示数据（仅在用户表为空时执行）：
 * 7 个账号、5 个分类、12 款电脑、近 30 天 37 笔不同状态的订单及对应支付/归还/评价记录、
 * 公告、FAQ、维护记录与客服工单，确保首页榜单、商品列表和数据看板开箱即有内容。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final DateTimeFormatter DAY_COMPACT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_COMPACT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String[] ADDRESSES = {
            "北京市海淀区中关村大街 27 号院 3 号楼 502",
            "上海市杨浦区邯郸路 220 号 8 栋 201",
            "广东省深圳市南山区科技园科苑路 15 号 A 座 1108",
            "浙江省杭州市西湖区文三路 478 号华星时代广场 2 幢 606",
            "江苏省南京市鼓楼区汉口路 22 号 4 舍 312",
            "四川省成都市武侯区科华北路 65 号 1 单元 902"
    };

    private final SysUserMapper userMapper;
    private final ComputerCategoryMapper categoryMapper;
    private final ComputerMapper computerMapper;
    private final ComputerStockMapper stockMapper;
    private final RentalOrderMapper orderMapper;
    private final PaymentRecordMapper paymentMapper;
    private final ReturnRecordMapper returnRecordMapper;
    private final ReviewMapper reviewMapper;
    private final MaintenanceRecordMapper maintenanceMapper;
    private final ServiceTicketMapper ticketMapper;
    private final ServiceMessageMapper messageMapper;
    private final AnnouncementMapper announcementMapper;
    private final FaqMapper faqMapper;
    private final ComputerFavoriteMapper favoriteMapper;
    private final PasswordEncoder passwordEncoder;
    private final HotRankService hotRankService;
    private final CacheService cacheService;

    private final Random random = new Random(20261222L);
    private final Map<Long, int[]> stockDelta = new HashMap<>();
    private final Map<Long, Integer> rentDelta = new HashMap<>();
    private final Map<Long, List<Review>> seedReviews = new HashMap<>();
    private int orderSeq = 0;
    private int paymentSeq = 0;
    private int ticketSeq = 0;
    private int addressIdx = 0;

    @Override
    public void run(ApplicationArguments args) {
        Long userCount = userMapper.selectCount(null);
        if (userCount != null && userCount > 0) {
            ensureHotRank();
            return;
        }
        log.info("首次启动，开始初始化演示数据...");
        List<SysUser> users = seedUsers();
        List<ComputerCategory> categories = seedCategories();
        List<Computer> computers = seedComputers(categories);
        seedOrders(users, computers);
        finalizeComputers(computers);
        seedAnnouncements();
        seedFaqs();
        seedMaintenance(users, computers);
        seedTickets(users);
        seedFavorites(users, computers);
        ensureHotRank();
        cacheService.evict(RedisKeys.COMPUTER_HOT, RedisKeys.COMPUTER_BRANDS, RedisKeys.ANNOUNCEMENTS,
                RedisKeys.FAQS, RedisKeys.STATS_DASHBOARD);
        cacheService.evictByPattern(RedisKeys.COMPUTER_DETAIL_PATTERN);
        log.info("演示数据初始化完成：管理员 admin/admin123，普通用户 zhangsan/123456 等");
    }

    private void ensureHotRank() {
        if (hotRankService.isEmpty()) {
            hotRankService.rebuild(computerMapper.selectList(null));
            log.info("已根据累计租赁次数重建 Redis 热门排行榜");
        }
    }

    // ==================== 用户 / 分类 / 电脑 ====================

    private List<SysUser> seedUsers() {
        LocalDateTime now = LocalDateTime.now();
        List<SysUser> list = new ArrayList<>();
        list.add(user("admin", "admin123", "林致远", "robot", "ADMIN", "13800000001", "admin@geekrent.cn", 1, now.minusDays(120)));
        list.add(user("zhangsan", "123456", "数码玩家小张", "fox", "USER", "13800138001", "zhangsan@example.com", 1, now.minusDays(46)));
        list.add(user("lisi", "123456", "自由设计师李思", "cat", "USER", "13800138002", "lisi@example.com", 2, now.minusDays(29)));
        list.add(user("wangwu", "123456", "电竞少年王五", "panda", "USER", "13800138003", "wangwu@example.com", 1, now.minusDays(17)));
        list.add(user("chenchen", "123456", "研究生陈晨", "astronaut", "USER", "13800138004", "chenchen@example.com", 2, now.minusDays(9)));
        list.add(user("zhaomin", "123456", "创业团队赵敏", "tiger", "USER", "13800138005", "zhaomin@example.com", 2, now.minusDays(4)));
        list.add(user("liuyang", "123456", "摄影师刘洋", "bear", "USER", "13800138006", "liuyang@example.com", 1, now.minusHours(6)));
        for (SysUser u : list) {
            userMapper.insert(u);
        }
        return list;
    }

    private SysUser user(String username, String rawPassword, String nickname, String avatar, String role,
                         String phone, String email, int gender, LocalDateTime createTime) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setNickname(nickname);
        u.setPhone(phone);
        u.setEmail(email);
        u.setAvatar(avatar);
        u.setGender(gender);
        u.setRole(role);
        u.setStatus(1);
        u.setCreateTime(createTime);
        u.setUpdateTime(createTime);
        if ("ADMIN".equals(role)) {
            u.setLastLoginTime(createTime.plusDays(1));
        } else {
            // 为演示用户生成合理的最近登录时间（2 小时前到 3 天前之间）
            u.setLastLoginTime(LocalDateTime.now().minusHours(2 + Math.floorMod(username.hashCode(), 70)));
        }
        return u;
    }

    private List<ComputerCategory> seedCategories() {
        List<ComputerCategory> list = new ArrayList<>();
        list.add(category("轻薄便携", "💻", "为移动办公与学习打造，兼顾性能与续航", 1));
        list.add(category("游戏电竞", "🎮", "满血显卡与高刷屏，畅玩 3A 大作与竞技游戏", 2));
        list.add(category("商务办公", "💼", "稳定可靠、接口齐全，适合企业办公与差旅", 3));
        list.add(category("设计创作", "🎨", "高色域屏幕与强劲性能，满足剪辑、建模与设计", 4));
        list.add(category("台式主机", "🖥️", "相同预算更强性能，适合固定工位与宿舍使用", 5));
        for (ComputerCategory c : list) {
            categoryMapper.insert(c);
        }
        return list;
    }

    private ComputerCategory category(String name, String icon, String description, int sort) {
        ComputerCategory c = new ComputerCategory();
        c.setName(name);
        c.setIcon(icon);
        c.setDescription(description);
        c.setSort(sort);
        c.setCreateTime(LocalDateTime.now().minusDays(60));
        return c;
    }

    private List<Computer> seedComputers(List<ComputerCategory> categories) {
        List<Computer> list = new ArrayList<>();
        // 分类顺序：0 轻薄便携, 1 游戏电竞, 2 商务办公, 3 设计创作, 4 台式主机
        list.add(computer("联想 ThinkPad X1 Carbon 2024", "联想", "21KC0001CD", categories.get(2).getId(),
                "i7-1360P", "Intel Iris Xe 核显", "16GB LPDDR5", "1TB NVMe SSD", "14 英寸 2.8K OLED",
                "Windows 11 专业版", "69.00", "2000.00", "12999.00", "商务旗舰,超轻 1.12kg,长续航",
                "Carbon 纤维机身仅重 1.12kg，2.8K OLED 屏幕色彩细腻。经典 ThinkPad 键盘配合指纹与面部识别，适合经常出差、需要长时间处理文档与表格的商务人士。",
                "/images/pc-01.svg", 8));
        list.add(computer("Apple MacBook Air 13 M3", "Apple", "MRXV3CH/A", categories.get(0).getId(),
                "Apple M3（8 核 CPU）", "10 核 Apple GPU", "16GB 统一内存", "512GB SSD", "13.6 英寸 Liquid 视网膜屏",
                "macOS Sonoma", "89.00", "2500.00", "8999.00", "macOS,18 小时续航,视频剪辑",
                "M3 芯片加持的轻薄本标杆，无风扇静音设计，最长 18 小时续航。适合学生、文字工作者、轻度剪辑与编程开发，体验 macOS 生态的高效与流畅。",
                "/images/pc-02.svg", 10));
        list.add(computer("Apple MacBook Pro 14 M3 Pro", "Apple", "MRX33CH/A", categories.get(3).getId(),
                "Apple M3 Pro（11 核 CPU）", "14 核 Apple GPU", "18GB 统一内存", "512GB SSD", "14.2 英寸 Liquid 视网膜 XDR",
                "macOS Sonoma", "149.00", "4000.00", "16999.00", "XDR 屏幕,专业创作,桌面级性能",
                "M3 Pro 芯片带来桌面级性能，XDR 屏幕支持 HDR 与广色域，配合 HDMI、SD 卡槽与 MagSafe 接口，是视频剪辑师、摄影师和开发者的移动工作站。",
                "/images/pc-03.svg", 4));
        list.add(computer("联想 拯救者 Y9000P 2024", "联想", "83DF0002CD", categories.get(1).getId(),
                "i9-14900HX", "RTX 4060 8GB 满血版", "32GB DDR5", "1TB NVMe SSD", "16 英寸 2.5K 240Hz",
                "Windows 11", "129.00", "3000.00", "9499.00", "满血 4060,240Hz 高刷,3A 大作",
                "旗舰级性能释放，i9-14900HX 搭配 140W 满血 RTX 4060，2.5K 240Hz 电竞屏支持 G-Sync。无论是 3A 大作还是视频渲染都能从容应对，平台人气王。",
                "/images/pc-04.svg", 12));
        list.add(computer("华硕 ROG 魔霸新锐 2024", "华硕", "G614JV", categories.get(1).getId(),
                "R9 7940HX", "RTX 4060 8GB", "16GB DDR5", "1TB NVMe SSD", "16 英寸 2.5K 240Hz",
                "Windows 11", "109.00", "2500.00", "8999.00", "ROG 信仰灯,液金散热,电竞",
                "ROG 经典电竞设计，A 面信仰灯可自定义灯效，CPU 采用液金导热，长时间游戏帧率稳定。适合追求个性与性能兼顾的玩家。",
                "/images/pc-05.svg", 6));
        list.add(computer("惠普 暗影精灵 10", "惠普", "16-ah0002TX", categories.get(1).getId(),
                "i7-14650HX", "RTX 4060 8GB", "16GB DDR5", "1TB NVMe SSD", "16.1 英寸 2.5K 240Hz",
                "Windows 11", "99.00", "2000.00", "7499.00", "高性价比,电竞入门,240Hz",
                "高性价比游戏本代表，2.5K 240Hz 屏幕与满功耗 RTX 4060 组合，散热模组经过重新设计，是学生党与入门玩家的首选。",
                "/images/pc-06.svg", 10));
        list.add(computer("戴尔 XPS 14", "戴尔", "XPS9440", categories.get(0).getId(),
                "Intel Core Ultra 7 155H", "RTX 4050 6GB", "32GB LPDDR5X", "1TB NVMe SSD", "14.5 英寸 3.2K OLED 触控屏",
                "Windows 11", "119.00", "3000.00", "13999.00", "OLED 触控,CNC 机身,创意设计",
                "CNC 铝合金一体成型机身，3.2K OLED 触控屏覆盖 100% DCI-P3 色域，兼顾轻薄与创作性能，适合设计师与商务精英。",
                "/images/pc-07.svg", 5));
        list.add(computer("华为 MateBook X Pro 2024", "华为", "MCLG-16", categories.get(2).getId(),
                "Intel Core Ultra 9 185H", "Intel Arc 核显", "32GB LPDDR5X", "1TB SSD", "14.2 英寸 3.1K 柔性 OLED",
                "Windows 11", "99.00", "2500.00", "11999.00", "980g 超轻,柔性 OLED,多屏协同",
                "整机仅 980g，14.2 英寸 3.1K 柔性 OLED 屏幕观感通透。支持多屏协同与超级终端，是移动办公与差旅人士的轻薄之选。",
                "/images/pc-08.svg", 8));
        list.add(computer("华硕 ProArt 创16 2024", "华硕", "H7604JV", categories.get(3).getId(),
                "R9 8945HS", "RTX 4070 8GB", "32GB DDR5", "1TB SSD", "16 英寸 3.2K OLED 120Hz",
                "Windows 11", "169.00", "4000.00", "14999.00", "4K OLED,创作者工具,4070",
                "专为创作者打造：3.2K 120Hz OLED 屏幕经过出厂校色，ASUS Dial 旋钮提升剪辑与绘图效率，RTX 4070 加速渲染与 AI 创作。",
                "/images/pc-09.svg", 4));
        list.add(computer("苹果 Mac mini M4", "Apple", "MU9D3CH/A", categories.get(4).getId(),
                "Apple M4（10 核 CPU）", "10 核 Apple GPU", "16GB 统一内存", "512GB SSD", "需自备显示器",
                "macOS Sonoma", "59.00", "1500.00", "5999.00", "小巧机身,静音,高性价比",
                "巴掌大小的机身蕴含 M4 芯片的强劲性能，前置接口方便插拔，运行安静。连接自己的显示器即可获得完整 macOS 桌面体验，适合宿舍与居家办公。",
                "/images/pc-10.svg", 6));
        list.add(computer("联想 拯救者刃 9000K 2024", "联想", "刃9000K-34IRZ", categories.get(4).getId(),
                "i7-14700K", "RTX 4070 Super 12GB", "32GB DDR5", "1TB SSD", "需自备显示器",
                "Windows 11", "119.00", "2500.00", "10999.00", "台式旗舰,4070S,水冷散热",
                "360 一体式水冷压制 i7-14700K，RTX 4070 Super 12GB 大显存轻松应对 2K 光追游戏与三维渲染。适合固定工位、宿舍与小型工作室。",
                "/images/pc-11.svg", 5));
        list.add(computer("微软 Surface Laptop 7", "微软", "ZGP-00009", categories.get(0).getId(),
                "高通骁龙 X Elite", "Adreno 核显", "16GB LPDDR5X", "512GB SSD", "13.8 英寸 PixelSense 120Hz 触控屏",
                "Windows 11", "79.00", "2000.00", "8988.00", "ARM 架构,20 小时续航,触控屏",
                "骁龙 X Elite 平台带来长达 20 小时的续航表现，3:2 比例 120Hz 触控屏适合阅读与笔记，金属机身质感出色，是移动学习的理想伴侣。",
                "/images/pc-12.svg", 7));
        for (Computer c : list) {
            c.setCreateTime(LocalDateTime.now().minusDays(50 - random.nextInt(20)));
            computerMapper.insert(c);
            int total = TOTAL_STOCK.getOrDefault(c.getName(), 5);
            ComputerStock stock = new ComputerStock();
            stock.setComputerId(c.getId());
            stock.setTotal(total);
            stock.setAvailable(total);
            stock.setRented(0);
            stock.setUpdateTime(LocalDateTime.now());
            stockMapper.insert(stock);
        }
        return list;
    }

    /** 按电脑名称暂存总库存，插入电脑后用于创建库存记录 */
    private final Map<String, Integer> TOTAL_STOCK = new HashMap<>();

    private Computer computer(String name, String brand, String model, Long categoryId, String cpu, String gpu, String ram,
                              String storage, String screen, String os, String dailyRent, String deposit, String originalPrice,
                              String tags, String description, String image, int totalStock) {
        Computer c = new Computer();
        c.setName(name);
        c.setBrand(brand);
        c.setModel(model);
        c.setCategoryId(categoryId);
        c.setCpu(cpu);
        c.setGpu(gpu);
        c.setRam(ram);
        c.setStorage(storage);
        c.setScreen(screen);
        c.setOs(os);
        c.setDescription(description);
        c.setImage(image);
        c.setDailyRent(new BigDecimal(dailyRent));
        c.setDeposit(new BigDecimal(deposit));
        c.setOriginalPrice(new BigDecimal(originalPrice));
        c.setTags(tags);
        c.setStatus(1);
        c.setRentCount(0);
        c.setViewCount(120 + random.nextInt(480));
        c.setRating(new BigDecimal("5.0"));
        c.setReviewCount(0);
        TOTAL_STOCK.put(name, totalStock);
        return c;
    }

    // ==================== 订单 / 支付 / 归还 / 评价 ====================

    private void seedOrders(List<SysUser> users, List<Computer> pcs) {
        SysUser zhangsan = users.get(1);
        SysUser lisi = users.get(2);
        SysUser wangwu = users.get(3);
        SysUser chenchen = users.get(4);
        SysUser zhaomin = users.get(5);
        SysUser liuyang = users.get(6);

        // 已完成订单（含评价、押金退还/扣款、逾期、续租）
        seedCompleted(zhangsan, pcs.get(3), 28, 5, 0, "0", 5, "性能释放很猛，2.5K 240Hz 打游戏非常丝滑，散热也压得住，下次还租。", "感谢支持！Y9000P 一直是我们最受欢迎的机型，欢迎再次租赁。", 0);
        seedCompleted(lisi, pcs.get(2), 26, 7, 0, "0", 5, "剪 4K 素材完全不卡，XDR 屏幕校色很准，中途续租了三天也很方便。", null, 3);
        seedCompleted(wangwu, pcs.get(5), 24, 4, 1, "0", 4, "性价比很高，就是归还晚了一天被收了逾期费，大家记得按时归还。", "感谢评价，逾期费用按日租金的 1.5 倍计算，建议到期前提前申请归还哦。", 0);
        seedCompleted(chenchen, pcs.get(0), 22, 6, 0, "0", 5, "写论文和查资料很舒服，键盘手感一流，机身很轻，带去图书馆毫无压力。", null, 0);
        seedCompleted(zhaomin, pcs.get(7), 20, 5, 0, "0", 5, "开会投屏和做 PPT 都很方便，980g 真的很轻，续航也够一天。", null, 0);
        seedCompleted(zhangsan, pcs.get(4), 18, 4, 0, "0", 4, "ROG 的灯效很帅，帧数稳定，美中不足是风扇声音稍微有点大。", null, 0);
        seedCompleted(liuyang, pcs.get(8), 16, 6, 0, "0", 5, "修图调色太爽了，OLED 屏幕素质顶级，接口也齐全。", null, 0);
        seedCompleted(lisi, pcs.get(6), 14, 4, 0, "200", 4, "整体质感很好，归还时发现外壳有轻微磕碰扣了 200 元，验收说明很清楚。", "抱歉给您带来困扰，赔偿标准已在验机时拍照确认，感谢理解。", 0);
        seedCompleted(wangwu, pcs.get(9), 13, 3, 0, "0", 5, "小巧安静，性能超出预期，接上自己的显示器就是一台生产力工具。", null, 0);
        seedCompleted(chenchen, pcs.get(1), 11, 4, 0, "0", 5, "续航是真的顶，充满电一天不用带充电器，写代码也很流畅。", null, 0);
        seedCompleted(zhaomin, pcs.get(10), 10, 3, 0, "0", 4, "4070S 做渲染很快，公司临时项目救急非常合适。", null, 0);
        seedCompleted(zhangsan, pcs.get(1), 9, 3, 0, "0", 5, "第一次用 macOS，上手很快，轻便适合出差。", null, 0);
        seedCompleted(liuyang, pcs.get(2), 8, 3, 0, "0", 5, "外出拍摄时直接租一台修图，比带自己的电脑方便多了。", null, 0);
        seedCompleted(chenchen, pcs.get(3), 7, 2, 0, "0", 5, "宿舍里打游戏太香了，网课和游戏两不误。", null, 0);
        seedCompleted(wangwu, pcs.get(11), 6, 2, 0, "0", 4, "续航很长，触控屏顺滑，部分专业软件兼容性一般。", null, 0);
        seedCompleted(lisi, pcs.get(8), 5, 2, 0, "0", 5, "第二次租了，依然稳定可靠。", null, 0);
        seedCompleted(zhaomin, pcs.get(5), 4, 2, 0, "0", 5, "给团队实习生配的临时机器，性能完全够用，流程也很省心。", null, 0);
        seedCompleted(zhaomin, pcs.get(3), 12, 4, 0, "0", 5, "团建活动租来打比赛，机器状态很好，客服响应也快。", null, 0);
        seedCompleted(wangwu, pcs.get(4), 21, 4, 0, "0", 5, "液金散热名不虚传，长时间游戏温度很稳。", null, 0);
        seedCompleted(liuyang, pcs.get(7), 15, 3, 0, "0", 4, "屏幕素质很好，轻度剪辑也够用。", null, 0);
        seedCompleted(zhangsan, pcs.get(5), 15, 2, 0, "0", 5, "备用机首选，价格实惠。", null, 0);

        // 租赁中
        seedRenting(zhangsan, pcs.get(0), 6, 12);
        seedRenting(wangwu, pcs.get(3), 4, 10);
        seedRenting(liuyang, pcs.get(8), 3, 7);
        seedRenting(zhaomin, pcs.get(10), 2, 10);
        seedRenting(chenchen, pcs.get(1), 15, 12); // 已逾期 2 天
        seedRenting(lisi, pcs.get(6), 1, 20);

        // 待归还（用户已申请，等待管理员验收）
        seedReturning(wangwu, pcs.get(4), 8, 5, 2); // 逾期 2 天
        seedReturning(zhangsan, pcs.get(9), 7, 5, 1); // 逾期 1 天

        // 待审核
        seedPendingReview(chenchen, pcs.get(5), 5, 5);
        seedPendingReview(liuyang, pcs.get(7), 2, 7);
        seedPendingReview(zhaomin, pcs.get(3), 1, 10);

        // 待支付
        seedPendingPay(liuyang, pcs.get(2), 8, 3);
        seedPendingPay(wangwu, pcs.get(11), 12, 4);

        // 已取消 / 已拒绝
        seedCancelledPaid(zhangsan, pcs.get(6), 12, 3, "行程变更，暂时不需要了");
        seedCancelledUnpaid(lisi, pcs.get(3), 9, 4);
        seedRejected(wangwu, pcs.get(2), 6, 3, "学生认证信息与收货人不一致，请补充材料后重新下单");
        log.info("已生成 {} 笔演示订单", orderSeq);
    }

    private RentalOrder baseOrder(SysUser user, Computer computer, LocalDateTime createTime, LocalDate startDate, int days) {
        RentalOrder o = new RentalOrder();
        o.setOrderNo("RO" + createTime.format(DAY_COMPACT) + String.format("%04d", ++orderSeq));
        o.setUserId(user.getId());
        o.setComputerId(computer.getId());
        o.setComputerName(computer.getName());
        o.setComputerImage(computer.getImage());
        o.setDailyRent(computer.getDailyRent());
        o.setDeposit(computer.getDeposit());
        o.setDays(days);
        o.setStartDate(startDate);
        o.setEndDate(startDate.plusDays(days));
        BigDecimal rent = money(computer.getDailyRent().multiply(BigDecimal.valueOf(days)));
        BigDecimal deposit = money(computer.getDeposit());
        o.setRentAmount(rent);
        o.setDepositAmount(deposit);
        o.setTotalAmount(money(rent.add(deposit)));
        o.setRenewAmount(BigDecimal.ZERO);
        o.setRenewCount(0);
        o.setReceiverName(user.getNickname());
        o.setReceiverPhone(user.getPhone());
        o.setReceiverAddress(ADDRESSES[(addressIdx++) % ADDRESSES.length]);
        o.setStatus(OrderStatus.PENDING_PAY);
        o.setCreateTime(createTime);
        o.setUpdateTime(createTime);
        return o;
    }

    private LocalDateTime dayTime(LocalDate date, int hourFrom, int hourTo) {
        return date.atTime(hourFrom + random.nextInt(hourTo - hourFrom), random.nextInt(60), random.nextInt(60));
    }

    private void seedCompleted(SysUser user, Computer pc, int createdDaysAgo, int rentDays, int overdueDays,
                               String damageFeeStr, int rating, String content, String reply, int renewDays) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 19);
        LocalDate startDate = createDate.plusDays(1);
        LocalDate endDate = startDate.plusDays(rentDays + renewDays);
        LocalDateTime payTime = createTime.plusMinutes(3);
        LocalDateTime approveTime = createTime.plusHours(1);
        LocalDate finishDate = endDate.plusDays(overdueDays);
        LocalDateTime finishTime = dayTime(finishDate, 14, 17);
        LocalDateTime applyTime = finishTime.minusHours(5);

        RentalOrder o = baseOrder(user, pc, createTime, startDate, rentDays);
        o.setEndDate(endDate);
        o.setStatus(OrderStatus.COMPLETED);
        o.setPayTime(payTime);
        o.setApproveTime(approveTime);
        o.setReturnApplyTime(applyTime);
        o.setFinishTime(finishTime);
        o.setCancelTime(null);
        o.setUpdateTime(finishTime);
        if (renewDays > 0) {
            BigDecimal renewAmount = money(pc.getDailyRent().multiply(BigDecimal.valueOf(renewDays)));
            o.setRenewAmount(renewAmount);
            o.setRenewCount(1);
        }
        orderMapper.insert(o);

        // 首付：租金 + 押金
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "ALIPAY", createTime, payTime, "订单租金及押金", 0);
        // 续租支付
        if (renewDays > 0) {
            LocalDateTime renewPayTime = startDate.plusDays(rentDays - 1L).atTime(11, random.nextInt(60));
            seedPayment(o, Dicts.PAY_BIZ_RENEW, o.getRenewAmount(), Dicts.PAY_STATUS_SUCCESS, "ALIPAY",
                    renewPayTime.minusMinutes(2), renewPayTime, "续租 " + renewDays + " 天", renewDays);
        }

        // 归还验收与押金结算
        BigDecimal damageFee = money(new BigDecimal(damageFeeStr));
        BigDecimal overdueFee = money(pc.getDailyRent().multiply(new BigDecimal("1.5")).multiply(BigDecimal.valueOf(overdueDays)));
        BigDecimal deduct = money(overdueFee.add(damageFee));
        BigDecimal deposit = o.getDepositAmount();
        BigDecimal refund = deposit.subtract(deduct);
        BigDecimal extra = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (refund.signum() < 0) {
            extra = refund.negate().setScale(2, RoundingMode.HALF_UP);
            refund = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        } else {
            refund = refund.setScale(2, RoundingMode.HALF_UP);
        }
        ReturnRecord rr = new ReturnRecord();
        rr.setOrderId(o.getId());
        rr.setOrderNo(o.getOrderNo());
        rr.setUserId(user.getId());
        rr.setComputerId(pc.getId());
        rr.setComputerName(pc.getName());
        rr.setApplyTime(applyTime);
        rr.setFinishTime(finishTime);
        rr.setActualReturnDate(finishDate);
        rr.setOverdueDays(overdueDays);
        rr.setOverdueFee(overdueFee);
        rr.setDamageFee(damageFee);
        rr.setDeductAmount(deduct);
        rr.setRefundAmount(refund);
        rr.setExtraFee(extra);
        rr.setInspectNote(overdueDays > 0 ? "外观完好，逾期 " + overdueDays + " 天，按规则收取逾期费。" : (damageFee.signum() > 0 ? "外壳轻微磕碰，协商收取赔偿费用。" : "外观与功能检查正常，配件齐全。"));
        rr.setInspector("林致远");
        rr.setStatus(1);
        rr.setCreateTime(applyTime);
        returnRecordMapper.insert(rr);
        if (refund.signum() > 0) {
            StringBuilder remark = new StringBuilder("归还验收完成，退还押金");
            if (deduct.signum() > 0) {
                remark.append("（已扣逾期费 ").append(overdueFee).append(" 元、损坏赔偿 ").append(damageFee).append(" 元）");
            }
            seedPayment(o, Dicts.PAY_BIZ_REFUND, refund, Dicts.PAY_STATUS_SUCCESS, "REFUND", finishTime, finishTime, remark.toString(), 0);
        }

        // 评价
        if (rating > 0) {
            Review review = new Review();
            review.setOrderId(o.getId());
            review.setUserId(user.getId());
            review.setComputerId(pc.getId());
            review.setRating(rating);
            review.setContent(content);
            LocalDateTime reviewTime = clampPast(finishTime.plusHours(3));
            review.setCreateTime(reviewTime);
            if (reply != null) {
                review.setReply(reply);
                review.setReplyTime(clampPast(reviewTime.plusHours(6)));
            }
            reviewMapper.insert(review);
            seedReviews.computeIfAbsent(pc.getId(), k -> new ArrayList<>()).add(review);
        }
        markStock(pc.getId(), 0, 0, 1);
    }

    private void seedRenting(SysUser user, Computer pc, int createdDaysAgo, int rentDays) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 19);
        LocalDate startDate = createDate.plusDays(1);
        LocalDateTime payTime = createTime.plusMinutes(5);
        LocalDateTime approveTime = createTime.plusHours(2);

        RentalOrder o = baseOrder(user, pc, createTime, startDate, rentDays);
        o.setStatus(OrderStatus.RENTING);
        o.setPayTime(payTime);
        o.setApproveTime(approveTime);
        o.setUpdateTime(approveTime);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "WECHAT", createTime, payTime, "订单租金及押金", 0);
        markStock(pc.getId(), 1, 1, 1);
    }

    private void seedReturning(SysUser user, Computer pc, int createdDaysAgo, int rentDays, int overdueDays) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 19);
        LocalDate startDate = createDate.plusDays(1);
        LocalDate endDate = startDate.plusDays(rentDays);
        LocalDateTime payTime = createTime.plusMinutes(6);
        LocalDateTime approveTime = createTime.plusHours(2);
        LocalDateTime applyTime = LocalDateTime.now().minusHours(2 + random.nextInt(4));

        RentalOrder o = baseOrder(user, pc, createTime, startDate, rentDays);
        o.setEndDate(endDate);
        o.setStatus(OrderStatus.RETURNING);
        o.setPayTime(payTime);
        o.setApproveTime(approveTime);
        o.setReturnApplyTime(applyTime);
        o.setUpdateTime(applyTime);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "ALIPAY", createTime, payTime, "订单租金及押金", 0);

        ReturnRecord rr = new ReturnRecord();
        rr.setOrderId(o.getId());
        rr.setOrderNo(o.getOrderNo());
        rr.setUserId(user.getId());
        rr.setComputerId(pc.getId());
        rr.setComputerName(pc.getName());
        rr.setApplyTime(applyTime);
        rr.setOverdueDays(0);
        rr.setOverdueFee(BigDecimal.ZERO);
        rr.setDamageFee(BigDecimal.ZERO);
        rr.setDeductAmount(BigDecimal.ZERO);
        rr.setRefundAmount(BigDecimal.ZERO);
        rr.setExtraFee(BigDecimal.ZERO);
        rr.setStatus(0);
        rr.setCreateTime(applyTime);
        returnRecordMapper.insert(rr);
        markStock(pc.getId(), 1, 1, 1);
    }

    private void seedPendingReview(SysUser user, Computer pc, int hoursAgo, int rentDays) {
        LocalDateTime createTime = LocalDateTime.now().minusHours(hoursAgo);
        LocalDate startDate = LocalDate.now().plusDays(1);
        RentalOrder o = baseOrder(user, pc, createTime, startDate, rentDays);
        o.setStatus(OrderStatus.PENDING_REVIEW);
        o.setPayTime(createTime.plusMinutes(4));
        o.setUpdateTime(o.getPayTime());
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "ALIPAY", createTime, o.getPayTime(), "订单租金及押金", 0);
        markStock(pc.getId(), 1, 0, 1);
    }

    private void seedPendingPay(SysUser user, Computer pc, int minutesAgo, int rentDays) {
        LocalDateTime createTime = LocalDateTime.now().minusMinutes(minutesAgo);
        LocalDate startDate = LocalDate.now().plusDays(1);
        RentalOrder o = baseOrder(user, pc, createTime, startDate, rentDays);
        o.setStatus(OrderStatus.PENDING_PAY);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_PENDING, null, createTime, null, "订单租金及押金", 0);
        markStock(pc.getId(), 1, 0, 0);
    }

    private void seedCancelledPaid(SysUser user, Computer pc, int createdDaysAgo, int rentDays, String reason) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 18);
        RentalOrder o = baseOrder(user, pc, createTime, createDate.plusDays(1), rentDays);
        LocalDateTime payTime = createTime.plusMinutes(5);
        LocalDateTime cancelTime = createTime.plusMinutes(50);
        o.setStatus(OrderStatus.CANCELLED);
        o.setPayTime(payTime);
        o.setCancelTime(cancelTime);
        o.setCancelReason(reason);
        o.setUpdateTime(cancelTime);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "WECHAT", createTime, payTime, "订单租金及押金", 0);
        seedPayment(o, Dicts.PAY_BIZ_REFUND, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "REFUND", cancelTime, cancelTime, "订单取消，全额退款", 0);
    }

    private void seedCancelledUnpaid(SysUser user, Computer pc, int createdDaysAgo, int rentDays) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 18);
        RentalOrder o = baseOrder(user, pc, createTime, createDate.plusDays(1), rentDays);
        LocalDateTime cancelTime = createTime.plusMinutes(12);
        o.setStatus(OrderStatus.CANCELLED);
        o.setCancelTime(cancelTime);
        o.setCancelReason("用户主动取消订单");
        o.setUpdateTime(cancelTime);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_CLOSED, null, createTime, null, "订单已取消，支付关闭", 0);
    }

    private void seedRejected(SysUser user, Computer pc, int createdDaysAgo, int rentDays, String reason) {
        LocalDate createDate = LocalDate.now().minusDays(createdDaysAgo);
        LocalDateTime createTime = dayTime(createDate, 10, 18);
        RentalOrder o = baseOrder(user, pc, createTime, createDate.plusDays(1), rentDays);
        LocalDateTime payTime = createTime.plusMinutes(4);
        LocalDateTime rejectTime = createTime.plusHours(2);
        o.setStatus(OrderStatus.REJECTED);
        o.setPayTime(payTime);
        o.setRejectReason(reason);
        o.setCancelTime(rejectTime);
        o.setUpdateTime(rejectTime);
        orderMapper.insert(o);
        seedPayment(o, Dicts.PAY_BIZ_ORDER, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "ALIPAY", createTime, payTime, "订单租金及押金", 0);
        seedPayment(o, Dicts.PAY_BIZ_REFUND, o.getTotalAmount(), Dicts.PAY_STATUS_SUCCESS, "REFUND", rejectTime, rejectTime, "审核未通过，全额退款", 0);
    }

    private void seedPayment(RentalOrder order, int bizType, BigDecimal amount, int status, String payType,
                             LocalDateTime createTime, LocalDateTime payTime, String remark, int extendDays) {
        PaymentRecord p = new PaymentRecord();
        p.setPaymentNo("PAY" + createTime.format(TIME_COMPACT) + String.format("%03d", (++paymentSeq) % 1000) + (paymentSeq % 10));
        p.setOrderId(order.getId());
        p.setOrderNo(order.getOrderNo());
        p.setUserId(order.getUserId());
        p.setAmount(money(amount));
        p.setBizType(bizType);
        p.setPayType(payType);
        p.setStatus(status);
        if (status == Dicts.PAY_STATUS_SUCCESS) {
            p.setTradeNo((bizType == Dicts.PAY_BIZ_REFUND ? "SIMRF" : "SIM") + createTime.format(TIME_COMPACT) + String.format("%03d", paymentSeq % 1000));
            p.setPayTime(payTime);
        }
        p.setExtendDays(extendDays);
        p.setRemark(remark);
        p.setCreateTime(createTime);
        paymentMapper.insert(p);
    }

    private void markStock(Long computerId, int active, int rented, int rentCount) {
        int[] d = stockDelta.computeIfAbsent(computerId, k -> new int[2]);
        d[0] += active;
        d[1] += rented;
        rentDelta.merge(computerId, rentCount, Integer::sum);
    }

    private void finalizeComputers(List<Computer> computers) {
        for (Computer c : computers) {
            ComputerStock stock = stockMapper.selectOne(new QueryWrapper<ComputerStock>().eq("computer_id", c.getId()));
            int[] d = stockDelta.getOrDefault(c.getId(), new int[2]);
            int total = stock.getTotal();
            stock.setRented(d[1]);
            stock.setAvailable(Math.max(0, total - d[0]));
            stock.setUpdateTime(LocalDateTime.now());
            stockMapper.updateById(stock);

            List<Review> reviews = seedReviews.getOrDefault(c.getId(), new ArrayList<>());
            BigDecimal rating = new BigDecimal("5.0");
            if (!reviews.isEmpty()) {
                int sum = 0;
                for (Review r : reviews) {
                    sum += r.getRating();
                }
                rating = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(reviews.size()), 1, RoundingMode.HALF_UP);
            }
            int rentCount = rentDelta.getOrDefault(c.getId(), 0);
            computerMapper.update(null, new UpdateWrapper<Computer>().eq("id", c.getId())
                    .set("rent_count", rentCount)
                    .set("rating", rating)
                    .set("review_count", reviews.size()));
            c.setRentCount(rentCount);
            c.setRating(rating);
        }
    }

    // ==================== 公告 / FAQ / 维护 / 工单 / 收藏 ====================

    private void seedAnnouncements() {
        LocalDateTime now = LocalDateTime.now();
        announcement("联想拯救者 Y9000P 2024 新机到库，库存充足",
                "同学们期待已久的 Y9000P 2024 已补充 12 台库存：i9-14900HX + 满血 RTX 4060 + 32GB 内存，2.5K 240Hz 电竞屏。日租金 129 元，押金 3000 元，支持 1 天起租与中途续租，欢迎在电脑列表页预约。",
                1, 1, now.minusDays(1));
        announcement("归还验机与押金退还规则说明",
                "1. 租期届满前可在「我的订单」中一键申请归还，工作人员将在 1 个工作日内完成验收；\n2. 逾期归还按日租金的 1.5 倍/天收取逾期费用，从押金中扣除；\n3. 验收完成且无损坏扣款时，押金将按原支付方式退回（演示环境为模拟实时到账，真实渠道通常 1-3 个工作日）；\n4. 如对验收结果有异议，可在「服务中心」提交工单，客服会重新核对验机记录。",
                1, 1, now.minusDays(4));
        announcement("短期租赁更灵活：1 天起租，支持在线续租",
                "无论是临时项目、社团活动还是期末周的论文与答辩，都可以按天租用高性能电脑。租赁期间如临时需要延长使用，在订单页选择「申请续租」，支付续租费用后应还日期自动顺延，无需重新下单。",
                0, 1, now.minusDays(8));
        announcement("客服中心上线：咨询、报修、投诉一站处理",
                "使用中遇到任何问题，都可以在「服务中心」提交工单并关联对应订单。常见问题可先查看帮助中心，专属客服会在工作时间内尽快回复。",
                0, 1, now.minusDays(12));
        announcement("【草稿】元旦假期门店营业时间调整",
                "元旦假期期间线下门店营业时间调整为 10:00-18:00，线上预约与支付功能不受影响。",
                0, 0, now.minusDays(2));
    }

    private void announcement(String title, String content, int pinned, int status, LocalDateTime time) {
        Announcement a = new Announcement();
        a.setTitle(title);
        a.setContent(content);
        a.setPinned(pinned);
        a.setStatus(status);
        a.setViewCount(40 + random.nextInt(300));
        a.setCreateTime(time);
        a.setUpdateTime(time);
        announcementMapper.insert(a);
    }

    private void seedFaqs() {
        faq("押金什么时候退还？", "归还验收完成且没有逾期、损坏等扣款后，押金会按原支付方式退回。演示环境为模拟实时到账，真实支付渠道通常需要 1-3 个工作日。", 1);
        faq("租金和押金怎么计算？", "首付金额 = 日租金 × 租赁天数 + 押金。续租时只需支付「日租金 × 续租天数」，不重复收取押金；归还时押金扣除逾期费和损坏赔偿后多退少补。", 2);
        faq("逾期归还会怎么收费？", "超过订单应还日期后，按「日租金 × 1.5 倍/天」收取逾期费用，在归还验收时从押金中扣除。建议到期前在订单页提前申请归还。", 3);
        faq("下单后多久需要完成支付？", "订单创建后请在 30 分钟内完成支付，超时未支付的订单会被系统自动取消并释放库存，需要重新下单。", 4);
        faq("如何申请续租？", "在「我的订单」中找到租赁中的订单，点击「申请续租」并选择续租天数，完成续租支付后应还日期会立即顺延。已逾期的订单需要先归还，不能续租。", 5);
        faq("可以提前归还吗？", "可以。租赁中的订单随时可以申请归还，租金按订单约定的租赁天数计算，提前归还不退还未使用的租金。", 6);
        faq("电脑出现故障怎么办？", "请在「服务中心」提交「故障报修」类型的工单并关联对应订单，描述故障现象。客服会协助远程排查，必要时安排换机或上门取件维修。", 7);
        faq("支持哪些支付方式？", "当前系统提供支付宝、微信支付两种模拟支付方式，仅用于演示完整支付流程，不会产生真实扣款。", 8);
        faq("收到电脑后需要检查什么？", "请第一时间检查外观、屏幕、接口和硬件配置是否与订单描述一致，并开机测试。如发现问题，请在 24 小时内联系客服处理。", 9);
    }

    private void faq(String question, String answer, int sort) {
        Faq f = new Faq();
        f.setQuestion(question);
        f.setAnswer(answer);
        f.setSort(sort);
        f.setStatus(1);
        f.setCreateTime(LocalDateTime.now().minusDays(30));
        f.setUpdateTime(LocalDateTime.now().minusDays(30));
        faqMapper.insert(f);
    }

    private void seedMaintenance(List<SysUser> users, List<Computer> pcs) {
        LocalDateTime now = LocalDateTime.now();
        maintenance(pcs.get(3), 1, "散热模组清灰与硅脂更换", "对 3 号库存机进行深度清灰，更换信越 7921 硅脂，满载温度下降约 8℃。", "120", 1, "林致远", now.minusDays(6), now.minusDays(6).plusHours(3));
        maintenance(pcs.get(1), 3, "键盘与屏幕深度清洁消毒", "使用专用清洁剂清洁键盘、触控板与屏幕，紫外消毒 15 分钟。", "30", 1, "林致远", now.minusDays(4), now.minusDays(4).plusHours(1));
        maintenance(pcs.get(5), 2, "风扇异响检测与轴承润滑", "用户反馈高负载时风扇有轻微异响，已拆机检测并补充润滑脂，待 24 小时烤机测试。", "80", 0, "林致远", now.minusHours(7), null);
        maintenance(pcs.get(0), 1, "电池健康度检测", "电池循环 46 次，健康度 97%，各项指标正常。", "0", 1, "林致远", now.minusDays(9), now.minusDays(9).plusHours(2));
        maintenance(pcs.get(4), 2, "键盘背光局部失灵，更换排线", "A 面键盘右侧背光不亮，已订购原厂排线，预计 2 天内完成更换。", "150", 0, "林致远", now.minusDays(1), null);
        maintenance(pcs.get(10), 3, "机箱除尘与风扇保养", "台式主机内部除尘，检查水冷管路无渗漏。", "40", 1, "林致远", now.minusDays(12), now.minusDays(12).plusHours(2));
    }

    private void maintenance(Computer pc, int type, String title, String description, String cost, int status,
                             String handler, LocalDateTime start, LocalDateTime finish) {
        MaintenanceRecord r = new MaintenanceRecord();
        r.setComputerId(pc.getId());
        r.setComputerName(pc.getName());
        r.setType(type);
        r.setTitle(title);
        r.setDescription(description);
        r.setCost(new BigDecimal(cost));
        r.setStatus(status);
        r.setHandler(handler);
        r.setStartTime(start);
        r.setFinishTime(finish);
        r.setCreateTime(start);
        maintenanceMapper.insert(r);
    }

    private void seedTickets(List<SysUser> users) {
        SysUser admin = users.get(0);
        // 工单 1：已回复
        LocalDateTime t1 = LocalDateTime.now().minusDays(2);
        ServiceTicket ticket1 = ticket(users.get(1).getId(), null, null, 2, "Y9000P 高负载时风扇声音偏大", 1, t1);
        message(ticket1.getId(), 1, users.get(1).getId(), "你好，我租的 Y9000P 在玩大型游戏时风扇声音比较大，想问下是否正常？需要怎么处理？", t1);
        message(ticket1.getId(), 2, admin.getId(), "您好，游戏本在满载运行时风扇转速较高属于正常现象。建议确认机器底部进风口没有被床单或桌面遮挡，并开启「均衡模式」使用。如果出现明显异响，可以预约到店检测或申请换机。", t1.plusMinutes(25));
        message(ticket1.getId(), 1, users.get(1).getId(), "好的，垫高之后声音小了很多，谢谢！", t1.plusMinutes(50));
        message(ticket1.getId(), 2, admin.getId(), "不客气，后续有任何问题随时联系我们，祝使用愉快。", t1.plusHours(1));
        ticketMapper.update(null, new UpdateWrapper<ServiceTicket>().eq("id", ticket1.getId())
                .set("last_message", "不客气，后续有任何问题随时联系我们，祝使用愉快。").set("last_time", t1.plusHours(1)));

        // 工单 2：待处理
        LocalDateTime t2 = LocalDateTime.now().minusHours(3);
        ServiceTicket ticket2 = ticket(users.get(2).getId(), null, null, 1, "续租的发票如何开具？", 0, t2);
        message(ticket2.getId(), 1, users.get(2).getId(),
                "公司报销需要发票，请问续租支付的费用可以单独开票吗？需要提供哪些信息？", t2);

        // 工单 3：已关闭
        LocalDateTime t3 = LocalDateTime.now().minusDays(6);
        ServiceTicket ticket3 = ticket(users.get(3).getId(), null, null, 4, "建议增加更多高刷电竞显示器", 2, t3);
        message(ticket3.getId(), 1, users.get(3).getId(), "希望后续能上线电竞显示器的租赁，搭配台式主机一起租就更方便了。", t3);
        message(ticket3.getId(), 2, admin.getId(), "感谢建议！电竞显示器租赁已在规划中，上线后会第一时间在公告中通知。", t3.plusHours(4));
        ticketMapper.update(null, new UpdateWrapper<ServiceTicket>().eq("id", ticket3.getId())
                .set("last_message", "感谢建议！电竞显示器租赁已在规划中，上线后会第一时间在公告中通知。").set("last_time", t3.plusHours(4)));
    }

    private ServiceTicket ticket(Long userId, Long orderId, String orderNo, int type, String title, int status, LocalDateTime time) {
        ServiceTicket t = new ServiceTicket();
        t.setTicketNo("TK" + time.format(DAY_COMPACT) + String.format("%04d", ++ticketSeq));
        t.setUserId(userId);
        t.setOrderId(orderId);
        t.setOrderNo(orderNo);
        t.setType(type);
        t.setTitle(title);
        t.setStatus(status);
        t.setLastMessage(title);
        t.setLastTime(time);
        t.setCreateTime(time);
        t.setUpdateTime(time);
        ticketMapper.insert(t);
        return t;
    }

    private void message(Long ticketId, int senderType, Long senderId, String content, LocalDateTime time) {
        ServiceMessage m = new ServiceMessage();
        m.setTicketId(ticketId);
        m.setSenderType(senderType);
        m.setSenderId(senderId);
        m.setContent(content);
        m.setCreateTime(time);
        messageMapper.insert(m);
    }

    private void seedFavorites(List<SysUser> users, List<Computer> pcs) {
        favorite(users.get(1).getId(), pcs.get(3).getId());
        favorite(users.get(1).getId(), pcs.get(2).getId());
        favorite(users.get(2).getId(), pcs.get(8).getId());
        favorite(users.get(2).getId(), pcs.get(1).getId());
        favorite(users.get(3).getId(), pcs.get(4).getId());
    }

    private void favorite(Long userId, Long computerId) {
        ComputerFavorite f = new ComputerFavorite();
        f.setUserId(userId);
        f.setComputerId(computerId);
        f.setCreateTime(LocalDateTime.now().minusDays(random.nextInt(10) + 1));
        favoriteMapper.insert(f);
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDateTime clampPast(LocalDateTime time) {
        LocalDateTime limit = LocalDateTime.now().minusMinutes(20);
        return time.isAfter(limit) ? limit : time;
    }
}
