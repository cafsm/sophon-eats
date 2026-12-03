package com.sophon.takeout.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端自助注册参数
 *
 * 只允许注册成普通员工（EMPLOYEE），角色由服务端写死，
 * 前端就算偷偷传 role=ADMIN 也不会生效。
 */
@Data
public class AdminRegisterDTO {

    @NotBlank(message = "请输入登录账号")
    @Size(min = 4, max = 32, message = "登录账号需 4-32 位")
    private String username;

    @NotBlank(message = "请输入密码")
    @Size(min = 6, max = 32, message = "密码需 6-32 位")
    private String password;

    @NotBlank(message = "请再次输入密码")
    private String confirmPassword;

    @NotBlank(message = "请输入姓名")
    @Size(max = 32, message = "姓名最长 32 位")
    private String name;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
