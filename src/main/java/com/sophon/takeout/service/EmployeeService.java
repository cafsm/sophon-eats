package com.sophon.takeout.service;

import com.sophon.takeout.common.BusinessException;
import com.sophon.takeout.common.JwtUtil;
import com.sophon.takeout.common.LoginAttemptGuard;
import com.sophon.takeout.common.Result;
import com.sophon.takeout.dto.AdminLoginDTO;
import com.sophon.takeout.dto.AdminRegisterDTO;
import com.sophon.takeout.dto.PasswordDTO;
import com.sophon.takeout.entity.Employee;
import com.sophon.takeout.mapper.EmployeeMapper;
import com.sophon.takeout.vo.AdminLoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 管理端账号业务：登录、新增账号、改密码
 */
@Service
@RequiredArgsConstructor
public class EmployeeService {

    /** 新增账号时的默认密码 */
    private static final String DEFAULT_PASSWORD = "123456";

    private final EmployeeMapper employeeMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginAttemptGuard loginAttemptGuard;

    /**
     * 登录：四道关卡，缺一不可
     *
     * ① 账号存在吗
     * ② 密码对得上吗
     * ③ 账号被停用了吗
     * ④ 签发令牌
     *
     * 注意 ① 和 ② 的报错文案完全一样 —— 这是刻意的。
     * 如果 ① 提示「账号不存在」、② 提示「密码错误」，攻击者就能靠报错差异
     * 一个个试出哪些账号是真实存在的（这叫「账号枚举」）。
     */
    public AdminLoginVO login(AdminLoginDTO dto) {
        String username = dto.getUsername().trim();

        // ⓪ 先看账号是否在锁定期：5 分钟内失败 5 次会锁 5 分钟
        loginAttemptGuard.checkLocked(username);

        // ① 查账号
        Employee employee = employeeMapper.getByUsername(username);
        if (employee == null) {
            // 账号不存在也要计入失败次数，防止攻击者靠报错差异枚举账号
            failLogin(username);
        }

        // ② 校验密码：不是解密比对，而是把明文再算一遍哈希，比较结果
        if (!passwordEncoder.matches(dto.getPassword(), employee.getPassword())) {
            failLogin(username);
        }

        // ③ 校验状态：密码对了，但账号可能已被管理员停用
        if (employee.getStatus() != null && employee.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }

        // ④ 登录成功：清空失败记录，然后签发令牌
        loginAttemptGuard.clear(username);
        String token = jwtUtil.createAdminToken(employee.getId(), employee.getUsername(), employee.getName());
        return new AdminLoginVO(token, employee.getId(), employee.getUsername(), employee.getName(), employee.getRole());
    }

    /**
     * 记录一次登录失败并抛出提示
     *
     * 第 5 次失败时直接返回「已锁定」，前 4 次仍返回统一的「账号或密码错误」，
     * 这样既能让用户知道被锁了，又不会额外泄露账号是否存在。
     */
    private void failLogin(String username) {
        if (loginAttemptGuard.recordFailure(username)) {
            throw new BusinessException(LoginAttemptGuard.LOCKED_MESSAGE);
        }
        throw new BusinessException("账号或密码错误");
    }

    /** 查当前登录人。返回前把密码哈希抹掉，避免跟着响应泄露出去 */
    public Employee getById(Long id) {
        Employee e = employeeMapper.getById(id);
        if (e != null) {
            e.setPassword(null);
        }
        return e;
    }

    /**
     * 员工列表：按条件筛，也能全查（TASK 03）
     *
     * name / status 都可以为 null：
     *   null（或 name 是空串/纯空格）表示不按这个条件筛，SQL 里对应的 <if> 不会拼进去。
     * 返回前逐个把 password 哈希抹掉，避免员工列表把所有人的密码哈希带出去。
     */
    public List<Employee> list(String name, Integer status) {
        // 空串和纯空格都当成「没传」，这样 ?name= 和 ?name=%20 都会退化成全查
        String keyword = StringUtils.hasText(name) ? name.trim() : null;
        List<Employee> list = employeeMapper.list(keyword, status);
        for (Employee e : list) {
            e.setPassword(null);
        }
        return list;
    }

    /**
     * 批量停用员工账号（TASK 04）
     *
     * 规则：
     *   1. ids 不能为空 —— 属于参数问题，返回 400
     *   2. 当前登录的管理员不能出现在 ids 里 —— 否则返回 4001，整批不执行
     *   3. 去重后交给一条 update ... where id in (...) 完成，返回实际停用的条数
     */
    public int batchDisable(List<Long> ids, Long currentId) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(Result.PARAM_ERROR, "请选择要停用的账号");
        }
        if (ids.contains(null)) {
            throw new BusinessException(Result.PARAM_ERROR, "账号编号不能为空");
        }
        // 去重：前端重复传了同一个 id 也只算一次
        List<Long> distinctIds = ids.stream().distinct().toList();
        if (currentId != null && distinctIds.contains(currentId)) {
            throw new BusinessException("不能停用当前登录账号");
        }
        return employeeMapper.batchDisable(distinctIds);
    }

    /**
     * 新增账号（管理端的「注册」）
     *
     * 三个关键动作：
     *   1. 查重 —— 应用层先挡一次
     *   2. encode —— 明文转哈希，绝不明文入库
     *   3. 兜底 —— 数据库唯一索引 uk_employee_username 挡住并发插入
     */
    public void save(Employee employee) {
        // 必填项为空属于参数问题，返回 400
        if (!StringUtils.hasText(employee.getUsername())) {
            throw new BusinessException(Result.PARAM_ERROR, "请输入登录账号");
        }
        if (!StringUtils.hasText(employee.getName())) {
            throw new BusinessException(Result.PARAM_ERROR, "请输入姓名");
        }
        if (employeeMapper.countByUsername(employee.getUsername().trim(), null) > 0) {
            throw new BusinessException("账号已存在，请更换");
        }

        // 没填密码就用默认密码
        String raw = StringUtils.hasText(employee.getPassword()) ? employee.getPassword() : DEFAULT_PASSWORD;

        employee.setUsername(employee.getUsername().trim());
        // ★ 核心：明文 → BCrypt 哈希。同一个密码每次 encode 结果都不同（因为盐随机）
        employee.setPassword(passwordEncoder.encode(raw));
        employee.setRole(StringUtils.hasText(employee.getRole()) ? employee.getRole() : "EMPLOYEE");
        employee.setStatus(employee.getStatus() == null ? 1 : employee.getStatus());

        employeeMapper.insert(employee);
    }

    /**
     * 自助注册（管理端「建立档案」）
     *
     * 只允许注册成普通员工，角色写死为 EMPLOYEE；
     * 密码同样先 BCrypt 加盐哈希，再落库。
     */
    public void register(AdminRegisterDTO dto) {
        // 两次密码不一致属于「填错了」，返回 400
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException(Result.PARAM_ERROR, "两次输入的密码不一致");
        }
        String username = dto.getUsername().trim();
        if (employeeMapper.countByUsername(username, null) > 0) {
            throw new BusinessException("该账号已在智子档案中，请更换");
        }

        Employee employee = new Employee();
        employee.setUsername(username);
        employee.setPassword(passwordEncoder.encode(dto.getPassword()));
        employee.setName(dto.getName().trim());
        employee.setPhone(dto.getPhone());
        employee.setRole("EMPLOYEE");
        employee.setStatus(1);
        employeeMapper.insert(employee);
    }

    /**
     * 修改密码
     *
     * 必须先验原密码，否则令牌被盗后攻击者可以直接改密占号。
     */
    public void changePassword(Long id, PasswordDTO dto) {
        Employee employee = employeeMapper.getById(id);
        // 查询不到数据（账号已被删除）返回 400
        if (employee == null) {
            throw new BusinessException(Result.PARAM_ERROR, "账号不存在");
        }
        // 原密码错误是业务错误，返回 4001；新密码太短是格式问题，返回 400
        if (!passwordEncoder.matches(dto.getOldPassword(), employee.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (dto.getNewPassword().length() < 6) {
            throw new BusinessException(Result.PARAM_ERROR, "新密码至少 6 位");
        }

        Employee update = new Employee();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        employeeMapper.update(update);
    }
}
