package com.rental.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记仅管理员可访问的控制器或接口方法，由 AuthInterceptor 依据实际匹配到的处理器统一校验。
 * 相比按 URL 前缀判断，直接检查处理器注解不受路径大小写、矩阵参数、编码等写法影响。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AdminOnly {
}
