package com.rental.security;

import com.rental.common.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UrlPathHelper;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 统一认证拦截器：
 * 1. 公开接口（登录注册、电脑浏览、公告、FAQ）无需登录，但携带有效令牌时也会解析用户，用于返回收藏状态；
 * 2. 其余 /api/** 接口必须登录；
 * 3. 管理端接口（控制器上标注 @AdminOnly 或路径匹配 /api/admin/**）需要 ADMIN 角色。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();
    private static final UrlPathHelper URL_PATH_HELPER = new UrlPathHelper();

    private final TokenService tokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Tomcat 线程会被复用：进入时先清理 ThreadLocal，避免上一次请求残留的登录信息
        UserContext.clear();
        try {
            return doPreHandle(request, handler);
        } catch (RuntimeException e) {
            // preHandle 抛异常（401/403）时 Spring 不会回调 afterCompletion，
            // 必须在这里主动清理，否则线程归还线程池后，下一个请求可能读到旧的登录身份
            UserContext.clear();
            throw e;
        }
    }

    private boolean doPreHandle(HttpServletRequest request, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = resolvePath(request);
        String token = resolveToken(request);
        if (token != null) {
            LoginUser user = tokenService.parseAndValidate(token);
            if (user != null) {
                UserContext.set(user);
            }
        }
        if (isPublic(request.getMethod(), uri)) {
            return true;
        }
        LoginUser user = UserContext.get();
        if (user == null) {
            throw new BizException(401, "登录状态已失效，请重新登录");
        }
        if (requiresAdmin(handler, uri) && !"ADMIN".equals(user.getRole())) {
            throw new BizException(403, "无管理员权限");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return null;
    }

    /**
     * 解码并规范化请求路径：去掉矩阵参数、折叠重复斜杠、处理 "." 与 ".."，使拦截器与 MVC 路由看到一致的路径
     * 先规范化再匹配，避免用 //api/admin/xx、/api/admin/../admin/xx 之类的变形路径绕过鉴权
     */
    private String resolvePath(HttpServletRequest request) {
        return StringUtils.cleanPath(URL_PATH_HELPER.getPathWithinApplication(request));
    }

    /**
     * 管理端接口判断：优先看实际处理器上的 @AdminOnly 注解（与路由匹配结果一致），同时保留路径匹配兜底
     * “注解 + 路径”双重校验：注解跟着 Controller 走，新增管理接口只要在类上标注 @AdminOnly 就自动受保护；
     * 路径匹配作为兜底，避免漏标注解的管理接口被普通用户访问
     */
    private boolean requiresAdmin(Object handler, String uri) {
        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            if (AnnotatedElementUtils.hasAnnotation(hm.getBeanType(), AdminOnly.class)
                    || hm.hasMethodAnnotation(AdminOnly.class)) {
                return true;
            }
        }
        return MATCHER.match("/api/admin/**", uri);
    }

    /**
     * 公开接口采用“可选登录”：即使携带有效令牌也会先解析用户（用于返回收藏状态），
     * 令牌失效时不报 401，而是当游客放行，不打断浏览；/api/auth/** 只包含登录、注册、验证码、退出，全部放行
     */
    private boolean isPublic(String method, String uri) {
        if (uri.startsWith("/api/auth/")) {
            return true;
        }
        if (!"GET".equalsIgnoreCase(method)) {
            return false;
        }
        return MATCHER.match("/api/computers", uri)
                || MATCHER.match("/api/computers/**", uri)
                || MATCHER.match("/api/categories", uri)
                || MATCHER.match("/api/announcements", uri)
                || MATCHER.match("/api/faqs", uri);
    }
}
