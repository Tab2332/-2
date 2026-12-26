package com.rental.common;

import lombok.Data;

import java.util.Collections;
import java.util.List;

/**
 * 分页响应结构
 */
@Data
public class PageResult<T> {

    private List<T> records;
    private long total;
    private long page;
    private long size;
    private long pages;

    public static <T> PageResult<T> of(List<T> records, long total, long page, long size) {
        PageResult<T> r = new PageResult<>();
        r.records = records == null ? Collections.<T>emptyList() : records;
        r.total = total;
        r.page = page;
        r.size = size;
        r.pages = size <= 0 ? 0 : (total + size - 1) / size;
        return r;
    }
}
