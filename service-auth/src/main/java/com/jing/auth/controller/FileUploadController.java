package com.jing.auth.controller;


import com.jing.auth.service.IUserService;
import com.jing.response.Result;
import com.jing.util.AliOssUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * 文件上传，只用于更新头像
 */
@RefreshScope
@RestController
public class FileUploadController {
    @Autowired
    private IUserService userService;
    @RequestMapping("/user/uploadPic")
    public Result<String> uploadUsePic(MultipartFile file) throws Exception {
        String originalFilename=file.getOriginalFilename();
        String fileName= UUID.randomUUID().toString()+originalFilename.substring(originalFilename.lastIndexOf("."));
        //file.transferTo(new File("D:\\2023-2024-3\\files\\"+fileName));
        String url = AliOssUtil.uploadFile(fileName,file.getInputStream());
        //调用代码更新头像uri
        userService.updateAvatar(url);
        return Result.success(url);

    }
}
