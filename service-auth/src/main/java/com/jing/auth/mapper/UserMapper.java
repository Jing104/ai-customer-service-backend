package com.jing.auth.mapper;

import com.jing.auth.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


@Mapper
public interface UserMapper {
    void add(@Param("userName")String userName,  @Param("password")String password);

    User findByUsername(String userName);

    void updateNickname(@Param("newNickname")String newNickname,@Param("id")Integer id);

    void deleteAccount(int id);

    void updateAvatar(@Param("avatarUrl")String avatarUrl, @Param("id")Integer id);

    void updatePwd(@Param("newPwd")String newPwd,@Param("id")Integer id);
}
