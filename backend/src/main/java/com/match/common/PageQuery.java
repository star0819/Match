package com.match.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 使用 @Valid @ModelAttribute PageQuery query 接收 page、size。 */
public record PageQuery(@Min(1) Integer page, @Min(1) @Max(MAX_SIZE) Integer size) {
    public static final int MAX_SIZE = 100;

    public PageQuery {
        if (page == null) page = 1;
        if (size == null) size = 10;
    }

    public <T> Page<T> toPage() {
        if (page < 1 || size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("分页参数超出范围");
        }
        return Page.of(page, size);
    }
}
