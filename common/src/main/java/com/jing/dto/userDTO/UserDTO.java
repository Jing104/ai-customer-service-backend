package com.jing.dto.userDTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserDTO {
    @NotNull
    private int id;
    @NotEmpty
    @Email
    private String userName;
    private String verifyCode;
    private String oldPass;
    private String pass;
    private String checkPass;
    private String nickname;
}
