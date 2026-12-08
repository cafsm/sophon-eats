package com.sophon.takeout.service;

import com.sophon.takeout.common.BusinessException;
import com.sophon.takeout.common.JwtUtil;
import com.sophon.takeout.common.Result;
import com.sophon.takeout.dto.UserLoginDTO;
import com.sophon.takeout.entity.User;
import com.sophon.takeout.mapper.UserMapper;
import com.sophon.takeout.vo.UserLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户端登录：手机号 + 短信验证码
 *
 * 这个类是全篇最值得看的一段代码：注册和登录被合并成了同一个方法。
 *
 * 为什么可以合并？
 *   手机号 + 验证码的方式里，「能不能证明这个手机号是你的」这一步，
 *   登录和注册是完全一样的。既然已经验证过了，就没必要再让用户填一次表单。
 *
 * 流程：
 *   验证码对不对 → 按手机号查人 → 查不到就插入 → 签发令牌
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAuthService {

    /** 验证码有效期：5 分钟 */
    private static final long CODE_TTL_MS = 5 * 60 * 1000L;

    /** 用 SecureRandom 生成验证码，比普通 Random 更难预测 */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    /**
     * 手机号 → 验证码。真实项目应放 Redis 并设置过期；
     * 课程作业只用单机内存，所以用 ConcurrentHashMap，保证多线程下安全。
     */
    private final Map<String, CodeEntry> codeStore = new ConcurrentHashMap<>();

    /** 一条验证码记录：验证码 + 过期时间（毫秒时间戳） */
    private record CodeEntry(String code, long expireAt) {
    }

    /**
     * 发送验证码
     *
     * 本次练习把它从「固定 123456」改成「6 位真随机」：
     *   1. 生成 6 位随机数
     *   2. 存进内存，5 分钟后过期
     *   3. 不再返回给前端，只打印到控制台代替发短信
     *
     * 真实项目这里应该调用短信服务商接口，并做频率限制
     * （同一手机号 60 秒一次、一天 10 次）。
     */
    public void sendCode(String phone) {
        // 手机号为空或格式不对属于参数问题，返回 400
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(Result.PARAM_ERROR, "手机号格式不正确");
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        codeStore.put(phone, new CodeEntry(code, System.currentTimeMillis() + CODE_TTL_MS));
        log.info("【智子外卖】手机号 {} 的登录验证码：{}（5 分钟内有效）", phone, code);
    }

    /**
     * 登录 / 注册
     */
    public UserLoginVO login(UserLoginDTO dto) {
        // ① 校验验证码：必须和刚发送的一致，且未过期；校验通过后立即删除（一次性）
        if (!verifyCode(dto.getPhone(), dto.getCode())) {
            throw new BusinessException("验证码不正确或已过期，请重新获取");
        }

        // ② 按手机号查人
        User user = userMapper.getByPhone(dto.getPhone());
        boolean isNew = false;

        // ③ 查不到 —— 这就是新用户，就地完成注册
        if (user == null) {
            user = new User();
            user.setPhone(dto.getPhone());
            // 昵称自动生成：智子用户 + 手机后四位，例如「智子用户1111」
            user.setName("智子用户" + dto.getPhone().substring(7));
            userMapper.insert(user);
            isNew = true;
        }

        // ④ 签发用户端令牌（用 user-secret，管理端接口验不过）
        String token = jwtUtil.createUserToken(user.getId());
        return new UserLoginVO(token, user.getId(), user.getPhone(), user.getName(), isNew);
    }

    /**
     * 校验验证码
     *
     * 三个条件同时满足才算通过：发过、没过期、内容一致。
     * 通过后立刻删除，防止同一个验证码被重复使用。
     */
    private boolean verifyCode(String phone, String code) {
        CodeEntry entry = codeStore.get(phone);
        if (entry == null) {
            return false;
        }
        // 过期就顺手清理，避免内存里堆积历史验证码
        if (entry.expireAt() < System.currentTimeMillis()) {
            codeStore.remove(phone, entry);
            return false;
        }
        if (!entry.code().equals(code)) {
            return false;
        }
        codeStore.remove(phone, entry);
        return true;
    }

    public User getById(Long id) {
        return userMapper.getById(id);
    }
}
