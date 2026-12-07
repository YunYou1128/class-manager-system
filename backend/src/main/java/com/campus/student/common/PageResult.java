package com.campus.student.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

/**
 * 统一分页结构：{ list, page, pageSize, total }
 */
@Data
public class PageResult<T> {

    private List<T> list;
    private long page;
    private long pageSize;
    private long total;

    public static <T> PageResult<T> of(IPage<T> p) {
        PageResult<T> r = new PageResult<>();
        r.list = p.getRecords();
        r.page = p.getCurrent();
        r.pageSize = p.getSize();
        r.total = p.getTotal();
        return r;
    }

    public static <T> PageResult<T> of(List<T> list, long page, long pageSize, long total) {
        PageResult<T> r = new PageResult<>();
        r.list = list;
        r.page = page;
        r.pageSize = pageSize;
        r.total = total;
        return r;
    }
}
