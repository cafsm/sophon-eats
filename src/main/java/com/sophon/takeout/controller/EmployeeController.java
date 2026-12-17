package com.sophon.takeout.controller;

import com.sophon.takeout.common.BaseContext;
import com.sophon.takeout.common.Result;
import com.sophon.takeout.dto.EmployeeDisableDTO;
import com.sophon.takeout.entity.Employee;
import com.sophon.takeout.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端员工账号接口：新增账号 + 按编号查询 + 条件列表
 *
 * 新增就是管理端的「注册」入口：由已登录的管理员在后台新增一个员工账号。
 * 和用户端的自助注册不同 —— 管理端不允许自己注册自己，
 * 只能由已有管理员开通，这是权限上的基本要求。
 *
 * 这个接口需要令牌（不在 excludePathPatterns 里），
 * 所以它也顺带演示了「带令牌才能调用受保护接口」。
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * 新增员工账号
     *
     * 请求体示例：
     * {
     *   "username": "wangwu",
     *   "password": "123456",
     *   "name": "王五",
     *   "phone": "13800000002",
     *   "role": "EMPLOYEE"
     * }
     */
    @PostMapping("/employee")
    public Result<Void> save(@RequestBody Employee employee) {
        employeeService.save(employee);
        return Result.success("账号创建成功", null);
    }

    /**
     * 按编号查账号（TASK 01）
     *
     * 前端地址：GET /admin/employee/3
     *
     * @PathVariable 的作用：把 URL 里的 {id} 取出来赋给方法参数 id。
     * 不加它的话，Spring 会以为 id 是 ?id=3 这种查询参数，路径上的 3 就取不到。
     *
     * 查不到（比如 /admin/employee/999）时，Service 返回 null，
     * 这里照样包成「成功 + data=null」，不抛异常，所以不会出现 500。
     * 密码哈希在 Service 里已经被抹掉，不会随响应泄露。
     */
    @GetMapping("/employee/{id}")
    public Result<Employee> getById(@PathVariable Long id) {
        return Result.success(employeeService.getById(id));
    }

    /**
     * 员工列表：按条件筛，也能全查（TASK 03）
     *
     * 前端地址：
     *   GET /admin/employees            都不传 → 查全部
     *   GET /admin/employees?name=王     只传 name → 姓名模糊匹配
     *   GET /admin/employees?status=0   只传 status → 状态等值匹配
     *   GET /admin/employees?name=王&status=1  都传 → 两个条件同时生效
     *
     * @RequestParam(required = false)：把 URL 里的查询参数 ?name=xxx 绑到方法参数。
     * required = false 表示「这个参数可以不传」，不传时值是 null；
     * 如果不写，Spring 会认为 name / status 必填，不传就会报 400 缺少请求参数。
     *
     * 注意：它和 @PathVariable 的区别 ——
     *   @PathVariable 取的是路径里的 /employee/{id}；
     *   @RequestParam 取的是问号后面的 ?name=xxx&status=1。
     */
    @GetMapping("/employees")
    public Result<List<Employee>> list(@RequestParam(required = false) String name,
                                       @RequestParam(required = false) Integer status) {
        return Result.success(employeeService.list(name, status));
    }

    /**
     * 批量停用员工账号（TASK 04）
     *
     * 前端地址：POST /admin/employees/disable
     * 请求体：  {"ids": [1, 2, 3]}
     *
     * @RequestBody：把请求体里的 JSON 转成 EmployeeDisableDTO 对象；
     *   和 @RequestParam（取问号后面的查询参数）、@PathVariable（取路径里的变量）都不同。
     *
     * BaseContext.getCurrentId()：当前登录管理员自己的 id（拦截器验完令牌后放进来的），
     *   传给 Service 用来挡住「把自己也停掉」这种误操作。
     *
     * 返回：data 是实际被停用的账号数量（已经是停用状态的不重复计数）。
     */
    @PostMapping("/employees/disable")
    public Result<Integer> batchDisable(@RequestBody EmployeeDisableDTO dto) {
        int count = employeeService.batchDisable(dto.getIds(), BaseContext.getCurrentId());
        return Result.success("已停用 " + count + " 个账号", count);
    }
}
