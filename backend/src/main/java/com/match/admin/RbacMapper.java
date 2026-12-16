package com.match.admin;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RbacMapper {
    record Item(long id, String code, String name) {}

    @Select("SELECT ID, CODE, NAME FROM SYS_ROLE ORDER BY CODE")
    List<Item> roles();

    @Select("SELECT ID, CODE, NAME FROM SYS_PERMISSION ORDER BY CODE")
    List<Item> permissions();

    @Select("SELECT ID FROM SYS_USER WHERE ID = #{id}")
    Long findUser(@Param("id") long id);

    @Select("""
            SELECT r.CODE FROM SYS_USER_ROLE ur JOIN SYS_ROLE r ON r.ID = ur.ROLE_ID
            WHERE ur.USER_ID = #{id} ORDER BY r.CODE
            """)
    List<String> assignedRoles(@Param("id") long id);

    // 第一次授权查询可能发生在等待锁之前；清除事务内的 MyBatis 一级缓存后再复核。
    @Options(flushCache = Options.FlushCachePolicy.TRUE, useCache = false)
    @Select("""
            SELECT ID FROM SYS_USER WHERE ID IN (#{actorId}, #{userId})
            ORDER BY ID FOR UPDATE
            """)
    List<Long> lockUsers(@Param("actorId") long actorId, @Param("userId") long userId);

    @Delete("DELETE FROM SYS_USER_ROLE WHERE USER_ID = #{id}")
    void clearRoles(@Param("id") long id);
}
