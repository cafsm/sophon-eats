package com.sophon.takeout.common;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 管理端登录失败次数保护
 *
 * 练习 2：同一账号 5 分钟内失败 5 次就锁定，锁定 5 分钟。
 *
 * 用 ConcurrentHashMap 存每个账号的失败次数，保证多线程同时登录时也安全：
 *   failures    —— 当前窗口内已经失败了几次
 *   windowStart —— 这一轮计数从什么时候开始
 *   lockedUntil —— 锁定到什么时候（0 表示没被锁）
 *
 * 登录成功后由 EmployeeService 调用 clear() 清零。
 */
@Component
public class LoginAttemptGuard {

    /** 允许的最大失败次数 */
    public static final int MAX_FAILURES = 5;

    /** 统计窗口：5 分钟 */
    public static final long WINDOW_MS = 5 * 60 * 1000L;

    /** 锁定时长：5 分钟 */
    public static final long LOCK_MS = 5 * 60 * 1000L;

    /** 统一的锁定提示，避免每个调用点各写一套文案 */
    public static final String LOCKED_MESSAGE = "登录失败次数过多，账号已锁定 5 分钟，请稍后再试";

    /** 单个账号的失败记录 */
    private static final class Attempt {
        private int failures;
        private long windowStart;
        private long lockedUntil;
    }

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    /**
     * 登录前先检查：账号是否还在锁定期
     *
     * 锁定期内即使密码正确也直接拒绝，否则暴力破解只要中途猜对一次就白锁了。
     */
    public void checkLocked(String username) {
        Attempt attempt = attempts.get(username);
        if (attempt == null) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (attempt) {
            if (attempt.lockedUntil > now) {
                throw new BusinessException(LOCKED_MESSAGE);
            }
            // 锁定已到期：清掉旧记录，让这次登录从零开始计数
            if (attempt.lockedUntil != 0) {
                attempts.remove(username, attempt);
            }
        }
    }

    /**
     * 记录一次失败
     *
     * @return true 表示这次失败刚好触发锁定，调用方应返回锁定提示
     */
    public boolean recordFailure(String username) {
        long now = System.currentTimeMillis();
        Attempt attempt = attempts.computeIfAbsent(username, k -> new Attempt());
        synchronized (attempt) {
            // 并发情况下可能已经被别的请求锁定了
            if (attempt.lockedUntil > now) {
                return true;
            }
            // 超过 5 分钟窗口，重新计数
            if (attempt.windowStart == 0 || now - attempt.windowStart > WINDOW_MS) {
                attempt.windowStart = now;
                attempt.failures = 0;
            }
            attempt.failures++;
            if (attempt.failures >= MAX_FAILURES) {
                attempt.lockedUntil = now + LOCK_MS;
                return true;
            }
            return false;
        }
    }

    /** 登录成功后清零，之前的失败次数不再累计 */
    public void clear(String username) {
        attempts.remove(username);
    }
}
