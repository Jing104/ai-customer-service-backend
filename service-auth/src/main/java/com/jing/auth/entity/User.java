package com.jing.auth.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

/**
 * 用户实体类
 */
@Data
@Validated
public class User {
    @NotNull
    private int id;
    @NotEmpty
    @Email
    private String userName;
    private String password;
    @NotEmpty
    @Pattern(regexp = "^\\S{1,16}$")
    private String nickname;
    private String userPic;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
    private boolean del;

}
