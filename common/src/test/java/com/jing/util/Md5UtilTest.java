package com.jing.util;

// 1. 统一使用 jupiter 包下的注解
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

// 2. 统一使用 jupiter 包下的断言
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("MD5工具类测试")
public class Md5UtilTest {

    @Test
    @DisplayName("测试MD5字符串生成是否正确")
    void testGetMD5String() { // JUnit 5 中方法可以不写 public
        String input = "123456";
        String expected = "e10adc3949ba59abbe56e057f20f883e";
        String actual = Md5Util.getMD5String(input);

        assertEquals(expected, actual, "MD5生成的哈希值不匹配");
    }

    @Test
    @DisplayName("测试MD5密码校验是否正确")
    void testCheckPassword() {
        String password = "hello";
        String md5 = Md5Util.getMD5String(password);

        assertTrue(Md5Util.checkPassword(password, md5), "密码校验应该返回true");
    }
}