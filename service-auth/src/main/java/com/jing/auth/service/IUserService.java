package com.jing.auth.service;

import com.jing.dto.userDTO.UserDTO;
import com.jing.auth.entity.User;

import com.jing.response.Result;

public interface IUserService {
    Result register(UserDTO userDTO);

    User findByUsername(String userName);


    Result login(User user);

    Result updateNickname(User user);

    Result deleteAccount(String token);

    Result updateAvatar(String avatarUrl);

    Result updatePwd(UserDTO userDTO,String token);

    String sendRandomVerificationCode(String userName);
    boolean isCodeValid(String email, String code, String s);

    Result logout(String token);

    Result newUpdatePwd(UserDTO userDTO, String token);

    String sendRandomUpdatePwdCode(String email);

    Result getVerificationCode(String userName);

    Result getUpdatePwdCode(String userName);
}
