package com.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.rental.common.BizException;
import com.rental.dto.LoginDTO;
import com.rental.dto.RegisterDTO;
import com.rental.entity.SysUser;
import com.rental.mapper.SysUserMapper;
import com.rental.redis.CacheService;
import com.rental.redis.RedisKeys;
import com.rental.security.LoginUser;
import com.rental.security.TokenService;
import com.rental.security.UserContext;
import com.rental.vo.CaptchaVO;
import com.rental.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 认证服务：图形验证码、注册、登录、退出
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(2);
    private static final int CAPTCHA_WIDTH = 132;
    private static final int CAPTCHA_HEIGHT = 44;

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redis;
    private final CacheService cacheService;
    private final TokenService tokenService;
    private final UserService userService;

    /**
     * 生成算术图形验证码，答案写入 Redis，2 分钟过期
     */
    public CaptchaVO createCaptcha() {
        int a = ThreadLocalRandom.current().nextInt(1, 10);
        int b = ThreadLocalRandom.current().nextInt(1, 10);
        int op = ThreadLocalRandom.current().nextInt(3);
        String expression;
        int answer;
        if (op == 0) {
            expression = a + " + " + b + " = ?";
            answer = a + b;
        } else if (op == 1) {
            if (a < b) {
                int t = a;
                a = b;
                b = t;
            }
            expression = a + " - " + b + " = ?";
            answer = a - b;
        } else {
            expression = a + " × " + b + " = ?";
            answer = a * b;
        }

        String uuid = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(RedisKeys.captcha(uuid), String.valueOf(answer), CAPTCHA_TTL);

        BufferedImage image = new BufferedImage(CAPTCHA_WIDTH, CAPTCHA_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(0xF3, 0xF6, 0xFB));
            g.fillRect(0, 0, CAPTCHA_WIDTH, CAPTCHA_HEIGHT);

            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < 5; i++) {
                g.setColor(new Color(120 + random.nextInt(110), 140 + random.nextInt(100), 160 + random.nextInt(80)));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(random.nextInt(CAPTCHA_WIDTH), random.nextInt(CAPTCHA_HEIGHT),
                        random.nextInt(CAPTCHA_WIDTH), random.nextInt(CAPTCHA_HEIGHT));
            }
            for (int i = 0; i < 28; i++) {
                g.setColor(new Color(150 + random.nextInt(90), 160 + random.nextInt(80), 180 + random.nextInt(70)));
                int x = random.nextInt(CAPTCHA_WIDTH);
                int y = random.nextInt(CAPTCHA_HEIGHT);
                g.fillOval(x, y, 2, 2);
            }

            g.setFont(new Font("Arial", Font.BOLD, 24));
            char[] chars = expression.toCharArray();
            int x = 10;
            for (char c : chars) {
                g.setColor(new Color(20 + random.nextInt(70), 30 + random.nextInt(70), 70 + random.nextInt(80)));
                double angle = (random.nextDouble() - 0.5) * 0.35;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.rotate(angle, x, CAPTCHA_HEIGHT / 2.0);
                g2.setFont(new Font("Arial", Font.BOLD, 22));
                g2.drawString(String.valueOf(c), x, 30);
                g2.dispose();
                x += (c == ' ' ? 6 : 15);
            }
        } finally {
            g.dispose();
        }

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            String base64 = Base64.getEncoder().encodeToString(out.toByteArray());
            return new CaptchaVO(uuid, "data:image/png;base64," + base64);
        } catch (Exception e) {
            throw new IllegalStateException("验证码生成失败", e);
        }
    }

    private void verifyCaptcha(String uuid, String code) {
        String key = RedisKeys.captcha(uuid);
        String expected = redis.opsForValue().get(key);
        // 验证码一次性使用：先读后删，无论对错都删除，同一 uuid 只能校验一次，防止暴力重试与重放
        redis.delete(key);
        if (expected == null) {
            throw new BizException("验证码已过期，请点击图片刷新");
        }
        if (code == null || !expected.equals(code.trim())) {
            throw new BizException("验证码错误，请重新输入");
        }
    }

    public void register(RegisterDTO dto) {
        verifyCaptcha(dto.getCaptchaUuid(), dto.getCaptchaCode());
        String username = dto.getUsername().trim();
        Long exists = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username));
        if (exists != null && exists > 0) {
            throw new BizException("用户名已被注册，请更换一个");
        }
        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        user.setNickname(nickname.isEmpty() ? username : nickname);
        user.setPhone(emptyToNull(dto.getPhone()));
        user.setEmail(emptyToNull(dto.getEmail()));
        user.setAvatar("robot");
        user.setGender(0);
        user.setRole("USER");
        user.setStatus(1);
        user.setCreateTime(now);
        user.setUpdateTime(now);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同名用户时由唯一索引兜底，转换为业务提示
            throw new BizException("用户名已被注册，请更换一个");
        }
        cacheService.evict(RedisKeys.STATS_DASHBOARD);
    }

    public LoginVO login(LoginDTO dto) {
        verifyCaptcha(dto.getCaptchaUuid(), dto.getCaptchaCode());
        SysUser user = userMapper.selectOne(new QueryWrapper<SysUser>().eq("username", dto.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException("账号已被禁用，请联系管理员");
        }
        LocalDateTime now = LocalDateTime.now();
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(now);
        userMapper.updateById(update);
        user.setLastLoginTime(now);

        String token = tokenService.createToken(user);
        return new LoginVO(token, userService.toVO(user, true));
    }

    public void logout() {
        LoginUser loginUser = UserContext.get();
        if (loginUser != null) {
            tokenService.logout(loginUser);
        }
    }

    private String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
