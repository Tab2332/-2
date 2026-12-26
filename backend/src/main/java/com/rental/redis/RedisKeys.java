package com.rental.redis;

/**
 * Redis Key 统一命名，前缀 rental: 便于区分业务
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /** 图形验证码：rental:captcha:{uuid} */
    public static String captcha(String uuid) {
        return "rental:captcha:" + uuid;
    }

    /** 登录令牌白名单：rental:token:{jti} */
    public static String token(String jti) {
        return "rental:token:" + jti;
    }

    /** 用户全部令牌集合：rental:user:tokens:{userId} */
    public static String userTokens(Long userId) {
        return "rental:user:tokens:" + userId;
    }

    /** 电脑详情缓存：rental:computer:detail:{id} */
    public static String computerDetail(Long id) {
        return "rental:computer:detail:" + id;
    }

    /** 电脑详情缓存扫描模式 */
    public static final String COMPUTER_DETAIL_PATTERN = "rental:computer:detail:*";

    public static final String COMPUTER_HOT = "rental:computer:hot";
    public static final String COMPUTER_BRANDS = "rental:computer:brands";

    /** 热门租赁排行榜（ZSet）：member=电脑ID，score=租赁热度 */
    public static final String HOT_RANK = "rental:hot:rank";

    /** 库存缓存：rental:stock:{computerId} */
    public static String stock(Long computerId) {
        return "rental:stock:" + computerId;
    }

    /** 库存分布式锁：rental:lock:stock:{computerId} */
    public static String stockLock(Long computerId) {
        return "rental:lock:stock:" + computerId;
    }

    /** 下单防重令牌：rental:order:submit:{token} */
    public static String orderSubmit(String token) {
        return "rental:order:submit:" + token;
    }

    public static final String ANNOUNCEMENTS = "rental:announcements";
    public static final String FAQS = "rental:faqs";
    public static final String STATS_DASHBOARD = "rental:stats:dashboard";

    public static String seqOrder(String day) {
        return "rental:seq:order:" + day;
    }

    public static String seqPayment(String day) {
        return "rental:seq:payment:" + day;
    }

    public static String seqTicket(String day) {
        return "rental:seq:ticket:" + day;
    }
}
