package com.jing.auth.service.impl;

import com.jing.dto.userDTO.UserDTO;
import com.jing.auth.entity.User;
import com.jing.auth.mapper.UserMapper;
import com.jing.auth.service.IUserService;
import com.jing.response.Result;
import com.jing.util.JwtUtil;
import com.jing.util.Md5Util;
import com.jing.util.ThreadLocalUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class UserServiceImpl implements IUserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private JavaMailSender mailSender;
    @Autowired
    private  StringRedisTemplate stringRedisTemplate;
    @Value("${spring.mail.username}")
    private  String FROM_EMAIL;

    /**
     * 验证码主方法
     * @param email
     * @return
     */
    @Override
    public String sendRandomVerificationCode(String email) {
        try{
            String code = generateRandomCode();
            updateVerificationCode(email, code, "register:");
            sendEmail(email, code, "您的注册验证码");
            return code;
        }catch (Exception e){
            e.printStackTrace();
            return  null;
        }


    }

    /**
     * 发送更改密码验证码到邮箱
     * @param email
     * @return
     */
    @Override
    public String sendRandomUpdatePwdCode(String email) {
        try{
            String code = generateRandomCode();
            updateVerificationCode(email, code, "updatePwd:");
            sendEmail(email, code, "您的更改密码验证码");
            return code;
        }catch (Exception e){
            e.printStackTrace();
            return  null;
        }

    }

    /**
     *
     * @param userName
     * @return
     */
    @Override
    public Result getVerificationCode(String userName) {
        try{
            User u = findByUsername(userName);
            if (u != null) {
                return Result.error("邮箱已被占用");
            }
            String verificationCode = sendRandomVerificationCode(userName);
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("验证码发送失败");
        }

    }

    /**
     * 获取更改密码验证码，内部方法
     * @param userName
     * @return
     */
    @Override
    public Result getUpdatePwdCode(String userName) {
        try{
            User u = findByUsername(userName);
            if (u == null) {
                return Result.error("邮箱不存在");
            }
            String verificationCode = sendRandomUpdatePwdCode(userName);
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("更改密码验证码获取失败");
        }

    }

    /**
     * 更新验证码，内部方法
     * @param email
     * @param code
     * @param prefix
     * @return
     */
    private Result updateVerificationCode(String email, String code, String prefix) {
        try{
            String key = prefix + email;
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            operations.getOperations().delete(key);
            operations.set(key, code, 2, TimeUnit.MINUTES);
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("更新缓存验证码失败");
        }


    }

    /**
     * 随机生成验证码，内部方法
     * @return
     */
    private String generateRandomCode() {
        try{
            return String.valueOf(new Random().nextInt(900000) + 100000);
        }catch (Exception e){
            e.printStackTrace();
            return  null;
        }

    }

    /**
     * 发送邮件，内部方法
     * @param toEmail
     * @param code
     * @param subject
     * @return
     */
    private Result sendEmail(String toEmail, String code, String subject) {
        try{
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(FROM_EMAIL);
            message.setTo(toEmail);
            message.setSubject("小米训练营5组-Jing104：");
            message.setText(subject + ": " + code + "\n验证码有效期为2分钟，请及时正确填写。\n请勿将验证码告诉他人，祝您生活愉快。");
            mailSender.send(message);
            return Result.success();
        }catch (Exception e ){
            e.printStackTrace();
            return Result.error("发送邮箱失败");
        }
    }

    /**
     * 验证验证码有效性，内部方法
     * @param email
     * @param code
     * @param prefix
     * @return
     */
    @Override
    public boolean isCodeValid(String email, String code, String prefix) {
        try{
            String key = prefix + email;
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            String nowCode = operations.get(key);
            return nowCode != null && nowCode.equals(code);
        }catch (Exception e){
            e.printStackTrace();
            return  false;
        }

    }

    /**
     * 用户注册
     * @param userDTO
     * @return
     */
    @Override
    public Result register(UserDTO userDTO) {
        try {
            String userName = userDTO.getUserName();
            String verificationCode = userDTO.getVerifyCode();
            String password = userDTO.getPass();
            String rePass = userDTO.getCheckPass();

            User u = findByUsername(userName);
            if (u != null) {
                return Result.error("邮箱已被占用");
            } else if (!password.equals(rePass)) {
                return Result.error("密码与重复密码不一致");
            } else if (!isCodeValid(userName, verificationCode, "register:")) {
                return Result.error("验证码无效");
            } else {
                String md5String = Md5Util.getMD5String(password);
                userMapper.add(userName, md5String);
                System.out.println(userDTO);
                // 重新获取刚插入的用户
                User insertedUser = userMapper.findByUsername(userName);
                if (insertedUser == null) {
                    return Result.error("注册失败，用户信息未获取");
                }
                System.out.println(insertedUser);
                String randomNickId = UUID.randomUUID().toString().substring(0, 8);
                userMapper.updateNickname("User_" + randomNickId, insertedUser.getId());

                return Result.success();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("注册失败");
        }
    }

    /**
     * 通过用户名（邮箱），获取用户信息，内部方法
     * @param userName
     * @return
     */

    @Override
    public User findByUsername(String userName) {
        try{
            return userMapper.findByUsername(userName);
        }catch (Exception e){
            e.printStackTrace();
            return  null;
        }

    }

    /**
     * 用户登录，生成并存储token
     * @param user
     * @return
     */
    @Override
    public Result login(User user) {
        try{
            String userName=user.getUserName();
            String password=user.getPassword();
            User u = userMapper.findByUsername(userName);
            String md5String = Md5Util.getMD5String(password);

            if (u == null) {
                return Result.error("用户名错误或不存在");
            } else if (!u.getPassword().equals(md5String)) {
                return Result.error("密码错误");
            } else {
                // 删除旧的令牌（如果存在）
                String oldTokenKey = "user:token:" + u.getId();
                String oldToken = (String) stringRedisTemplate.opsForValue().get(oldTokenKey);
                if (oldToken != null) {
                    stringRedisTemplate.delete(oldToken);
                }

                // 生成新的令牌
                Map<String, Object> claims = new HashMap<>();
                claims.put("id", u.getId());
                claims.put("userName", u.getUserName());
                String token = JwtUtil.genToken(claims);

                // 将新的令牌储存
                ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
                operations.set(token, String.valueOf(u.getId()), 24, TimeUnit.HOURS);
                operations.set(oldTokenKey, token, 24, TimeUnit.HOURS);

                return Result.success(token);
            }
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("用户登陆失败");
        }

    }


    /*public Result login(String userName, String password)
    {
        User u =userMapper.findByUsername(userName);
        String md5String= Md5Util.getMD5String(password);
        if(u==null)
        {
            return Result.error("用户名错误或不存在");

        }
        else if(!u.getPassword().equals(md5String)){
            return Result.error("密码错误");
        }
        else{
            Map<String,Object> claims= new HashMap<>();
            claims.put("id",u.getId());
            claims.put("userName",u.getuserName());
            String token= JwtUtil.genToken(claims);
            //将令牌储存
            ValueOperations<String,String> operations =stringRedisTemplate.opsForValue();
            operations.set(token,token,24, TimeUnit.HOURS);
            return Result.success(token);
        }
    }*/

    @Override
    public Result updateNickname(User user) {
        try{
            String newNickname=user.getNickname();

            Map<String,Object> claimsMap= ThreadLocalUtil.get();
            Integer id= (Integer) claimsMap.get("id");
            String userName= (String) claimsMap.get("userName");
            User u=userMapper.findByUsername(userName);
            if(u==null)
            {
                return Result.error("用户名错误或不存在");
            }
            if(u.getNickname().equals(newNickname))
            {
                return Result.error("新昵称与旧昵称相同");
            }
            userMapper.updateNickname(newNickname,id);
            return  Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("昵称更新失败");
        }

    }

    @Override
    public Result deleteAccount(String token) {
        try{
            Boolean hasKey = stringRedisTemplate.hasKey(token);

            if (Boolean.TRUE.equals(hasKey)) {
                Map<String,Object> claimsMap=ThreadLocalUtil.get();
                Integer id= (Integer) claimsMap.get("id");

                if (id != null) {
                    // 删除存储的令牌
                    stringRedisTemplate.delete(token);
                    stringRedisTemplate.delete("user:token:" + id);
                    userMapper.deleteAccount(id);
                }

            }
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("用户注销失败");
        }


    }

    @Override
    public Result updateAvatar(String avatarUrl) {
        try{
            Map<String,Object> claimsMap=ThreadLocalUtil.get();
            Integer id= (Integer) claimsMap.get("id");
            userMapper.updateAvatar(avatarUrl,id);
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("头像更新失败");
        }
        
    }

    @Override
    public Result updatePwd(UserDTO userDTO, String token) {
        try{
            // 参数校验
            String oldPwd = userDTO.getOldPass();
            String newPwd = userDTO.getPass();
            String rePwd = userDTO.getCheckPass();
            if (!StringUtils.hasLength(oldPwd) || !StringUtils.hasLength(newPwd) || !StringUtils.hasLength(rePwd)) {
                return Result.error("有参数未填写");
            }

            // 获取当前用户信息
            Map<String, Object> claimsMap = ThreadLocalUtil.get();
            String userName = (String) claimsMap.get("userName");
            User loginUser = userMapper.findByUsername(userName);

            // 验证旧密码
            if (!loginUser.getPassword().equals(Md5Util.getMD5String(oldPwd))) {
                return Result.error("原密码不正确");
            }

            // 检查新密码一致性
            if (!rePwd.equals(newPwd)) {
                return Result.error("两次填写的新密码不一致");
            }

            // 更新密码
            String md5NewPwd = Md5Util.getMD5String(newPwd);
            Integer id = (Integer) claimsMap.get("id");
            userMapper.updatePwd(md5NewPwd, id);

            // 删除旧令牌
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            operations.getOperations().delete(token);
            // 可选：生成新的令牌
        /*Map<String, Object> newClaims = new HashMap<>();
        newClaims.put("id", loginUser.getId());
        newClaims.put("userName", loginUser.getuserName());
        String newToken = JwtUtil.genToken(newClaims);
        operations.set(newToken, String.valueOf(loginUser.getId()), 24, TimeUnit.HOURS);
        operations.set("user:token:" + loginUser.getId(), newToken, 24, TimeUnit.HOURS);
        */
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("密码更新失败");
        }



    }

    @Override
    public Result logout(String token) {
        try{
            if (token == null || token.isEmpty()) {
                return Result.error("无效的令牌");
            }

            // 检查令牌是否存在
            Boolean hasKey = stringRedisTemplate.hasKey(token);

            if (Boolean.TRUE.equals(hasKey)) {
                Map<String,Object> claimsMap=ThreadLocalUtil.get();
                Integer id= (Integer) claimsMap.get("id");

                if (id != null) {
                    // 删除存储的令牌
                    stringRedisTemplate.delete(token);
                    stringRedisTemplate.delete("user:token:" + id);
                    return Result.success();
                } else {
                    return Result.error("令牌无效或已过期");
                }
            } else {
                return Result.error("令牌无效或已过期");
            }
        }catch (Exception e){
            e.printStackTrace();
            return  Result.error("登出失败");
        }

    }

    @Override
    public Result newUpdatePwd(UserDTO userDTO, String token) {
        try{
            String email = userDTO.getUserName();
            String inputCode = userDTO.getVerifyCode();
            String newPassword = userDTO.getPass();
            String repeatNewPassword = userDTO.getCheckPass();

            // 验证参数
            if (!StringUtils.hasText(email) || !StringUtils.hasText(inputCode) || !StringUtils.hasText(newPassword) || !StringUtils.hasText(repeatNewPassword)) {
                return Result.error("参数不完整");
            }
            if (!newPassword.equals(repeatNewPassword)) {
                return Result.error("新密码和重复新密码不一致");
            }

            // 验证 token 并获取 user_id 和 userName
            Map<String, Object> claims = JwtUtil.parseToken(token);
            if (claims == null) {
                return Result.error("无效的令牌");
            }
            Integer userId = (Integer) claims.get("id");
            String userName = String.valueOf(claims.get("userName"));
            if (!userName.equals(email)) {
                return Result.error("邮箱不匹配");
            }

            // 验证验证码
            if (!isCodeValid(email, inputCode, "updatePwd:")) {
                return Result.error("验证码无效或已过期");
            }

            // 更新密码
            User user = userMapper.findByUsername(userName);
            if (user == null) {
                return Result.error("用户不存在");
            }
            String md5NewPassword = Md5Util.getMD5String(newPassword);
            userMapper.updatePwd(md5NewPassword, userId);

            // 使旧的验证码失效
            String codeKey = "updatePwd:" + email;
            stringRedisTemplate.delete(codeKey);

            // 删除旧令牌
            ValueOperations<String, String> operations = stringRedisTemplate.opsForValue();
            operations.getOperations().delete(token);
            return Result.success();
        }catch (Exception e){
            e.printStackTrace();
            return Result.error("密码更新失败");
        }
    }
    /*public Result logout(String token) {
        if (token == null || token.isEmpty()) {
            return Result.error("无效的令牌");
        }

        // 从 Redis 中删除令牌
        Boolean hasKey = stringRedisTemplate.hasKey(token);

        if (Boolean.TRUE.equals(hasKey)) {
            stringRedisTemplate.delete(token);
            return Result.success();
        } else {
            return Result.error("令牌无效或已过期");
        }
    }*/

}
