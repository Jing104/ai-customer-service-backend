package com.jing.auth.controller;

import com.jing.dto.userDTO.UserDTO;
import com.jing.auth.entity.User;
import com.jing.auth.service.IUserService;
import com.jing.response.Result;
import com.jing.util.ThreadLocalUtil;
import jakarta.validation.constraints.Email;
import org.hibernate.validator.constraints.URL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * @author 于钊京
 *用户 Controller
 */
@RestController
@RequestMapping("/user")
@RefreshScope
@Validated
public class UserController {
    @Autowired
    private IUserService userService;

    /**
     *
     * @param userName
     * @return
     * 获取验证码
     */
    @RequestMapping("/getVerificationCode")
    public Result getVerificationCode(@RequestParam @Email String userName) {
        return userService.getVerificationCode(userName);
    }

    /**
     * 获取更改密码的验证码
     * @param userName
     * @return
     */
    @RequestMapping("/getUpdatePwdCode")
    public Result getUpdatePwdCode(@RequestParam @Email String userName) {
        return userService.getUpdatePwdCode(userName);

    }

    /**
     * 注册
     * @param userDTO
     * @return
     */
    @PostMapping("/register")
    public Result register(@RequestBody UserDTO userDTO) {
        System.out.println(userDTO);
        return userService.register(userDTO);
    }

    /**
     * 登录
     * @param user
     * @return
     */
    @RequestMapping("/login")
    public Result login(@RequestBody User user)
    {
        return userService.login(user);

    }

    /**
     * 获取用户信息
     * @return
     */
    @RequestMapping("/userInfo")
    public Result<User> userInfo(/*@RequestHeader(name="Authorization") String token*/)
    {
        //重新解析
        // Map<String,Object> claimsMap= JwtUtil.parseToken(token);
        Map<String,Object> claimsMap= ThreadLocalUtil.get();
        String userName= (String) claimsMap.get("userName");
        User user =userService.findByUsername(userName);
        return Result.success(user);
    }

    /**
     * 更新用户昵称
     * @param user
     * @return
     */
    @RequestMapping("/updateNickname")
    public Result updateNickname(@RequestBody User user)
    {

        return userService.updateNickname(user);

    }

    /**
     * 注销用户
     * @param token
     * @return
     */
    @RequestMapping("/deleteAccount")
    public Result deleteAccount(@RequestHeader(name = "Authorization") String token)
    {

        return userService.deleteAccount(token);
    }

    /**
     * 更新头像
     * @param avatarUrl
     * @return
     */
    @RequestMapping("/updateAvatar")
    public Result updateAvatar(@RequestParam @URL String avatarUrl)
    {

        return userService.updateAvatar(avatarUrl);
    }
//    @RequestMapping("/updatePwd")
//    public Result updatePwd(@RequestBody UserDTO userDTO ,@RequestHeader(name = "Authorization") String token){
//        return userService.updatePwd(userDTO,token);
//
//    }

    /**
     * 邮箱验证修改密码
     * @param userDTO
     * @param token
     * @return
     */
    @RequestMapping("/newUpdatePwd")
    public Result newUpdatePwd(@RequestBody UserDTO userDTO, @RequestHeader (name = "Authorization") String token) {
        return userService.newUpdatePwd(userDTO, token);
    }

    /**
     * 登出
     * @param token
     * @return
     */
    @RequestMapping("logout")
    public Result logout(@RequestHeader(name = "Authorization") String token)
    {
        return userService.logout(token);
    }


}
