package com.match.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;

/** 保持接口字段稳定，不把 MyBatis-Plus 内部配置暴露给客户端。 */
public record PageResult<T>(long page, long size, long total, List<T> records) {

    public static <T> PageResult<T> from(IPage<T> page) {
        return new PageResult<>(page.getCurrent(), page.getSize(), page.getTotal(),
                List.copyOf(page.getRecords()));
    }
}
