package com.sophon.takeout.controller;

import com.sophon.takeout.common.BaseContext;
import com.sophon.takeout.common.BusinessException;
import com.sophon.takeout.common.Result;
import com.sophon.takeout.dto.UserLoginDTO;
import com.sophon.takeout.entity.User;
import com.sophon.takeout.service.UserAuthService;
import com.sophon.takeout.vo.UserLoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户端认证接口（手机号 + 验证码，首次登录自动注册）
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserAuthController {

    private final UserAuthService userAuthService;

    /**
     * 发送验证码
     *
     * 练习 1：验证码改为真随机，并且不再放进响应返回给前端。
     * 现在只提示「已发送」，真正的验证码打印在服务端控制台里，代替短信。
     */
    @PostMapping("/sendCode")
    public Result<Void> sendCode(@RequestParam String phone) {
        userAuthService.sendCode(phone);
        return Result.success("验证码已发送，请查看服务端控制台", null);
    }

    /**
     * 登录 / 注册
     *
     * 一个接口两件事：
     *   老用户 → 登录成功
     *   新用户 → 自动注册后登录成功（isNewUser = true）
     */
    @PostMapping("/login")
    public Result<UserLoginVO> login(@RequestBody @Valid UserLoginDTO dto) {
        UserLoginVO vo = userAuthService.login(dto);
        return Result.success(vo.getIsNewUser() ? "欢迎新用户，已自动注册" : "登录成功", vo);
    }

    /**
     * 查当前登录用户
     *
     * 这个接口不在 excludePathPatterns 里，所以必须带令牌才能访问。
     * 它是验证「拦截器 + ThreadLocal」是否生效最简单的方式。
     */
    @GetMapping("/info")
    public Result<User> info() {
        User user = userAuthService.getById(BaseContext.getCurrentId());
        // 令牌有效但用户已被删除：查询不到数据，返回 400
        if (user == null) {
            throw new BusinessException(Result.PARAM_ERROR, "未找到该用户");
        }
        return Result.success(user);
    }
}
