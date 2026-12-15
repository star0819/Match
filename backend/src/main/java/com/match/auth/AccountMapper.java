package com.match.auth;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AccountMapper {
    record LoginRow(long id, String passwordHash, int status) {
        @Override
        public String toString() {
            return "LoginRow[id=" + id + ", status=" + status + "]";
        }
    }

    @Select("SELECT SEQ_SYS_USER.NEXTVAL FROM DUAL")
    long nextId();

    @Insert("""
            INSERT INTO SYS_USER (ID, USERNAME, PASSWORD_HASH, STATUS)
            VALUES (#{id}, #{username}, #{passwordHash}, 1)
            """)
    void insertUser(@Param("id") long id, @Param("username") String username,
                    @Param("passwordHash") String passwordHash);

    @Insert("""
            INSERT INTO SYS_USER_ROLE (USER_ID, ROLE_ID)
            SELECT #{userId}, ID FROM SYS_ROLE WHERE CODE = #{roleCode}
            """)
    int grant(@Param("userId") long userId, @Param("roleCode") String roleCode);

    @Select("SELECT ID, PASSWORD_HASH, STATUS FROM SYS_USER WHERE USERNAME = #{username}")
    LoginRow findLogin(@Param("username") String username);

    @Select("SELECT USERNAME FROM SYS_USER WHERE ID = #{id} AND STATUS = 1")
    String activeUsername(@Param("id") long id);

    @Select("""
            SELECT r.CODE FROM SYS_USER u
            JOIN SYS_USER_ROLE ur ON ur.USER_ID = u.ID
            JOIN SYS_ROLE r ON r.ID = ur.ROLE_ID
            WHERE u.ID = #{id} AND u.STATUS = 1
            ORDER BY r.CODE
            """)
    List<String> roles(@Param("id") long id);

    @Select("""
            SELECT DISTINCT p.CODE FROM SYS_USER u
            JOIN SYS_USER_ROLE ur ON ur.USER_ID = u.ID
            JOIN SYS_ROLE_PERMISSION rp ON rp.ROLE_ID = ur.ROLE_ID
            JOIN SYS_PERMISSION p ON p.ID = rp.PERMISSION_ID
            WHERE u.ID = #{id} AND u.STATUS = 1
            ORDER BY p.CODE
            """)
    List<String> permissions(@Param("id") long id);
}
