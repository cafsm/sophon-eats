package com.sophon.takeout;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 注册与登录功能教学示例 —— 启动类
 *
 * 只包含认证相关的代码：登录、注册、令牌签发、令牌校验。
 * 没有菜品、订单、购物车等业务，方便专注理解认证链路。
 */
@SpringBootApplication
@MapperScan("com.sophon.takeout.mapper")
public class SophonAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(SophonAuthApplication.class, args);
        System.out.println("""

                ============================================================
                  智子外卖 · SOPHON EATS 启动成功
                  接入地址 : http://localhost:8090

                  Admin login : POST /admin/login
                                {"username":"admin","password":"123456"}
                  User  login : POST /user/login
                                {"phone":"13800001111","code":"<控制台输出的 6 位验证码>"}
                                验证码不再返回给前端，发送后打印在本控制台
                  Test file   : api.http
                ============================================================
                """);
    }
}
