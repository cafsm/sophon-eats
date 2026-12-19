# 智子外卖 · SOPHON EATS

> 三体世界 · 恒纪元接入网关
> 注册与登录模块（课程作业版）

本项目在老师提供的《注册与登录功能 · 教学源码》基础上继续开发：
保留原有的 BCrypt 密码哈希、JWT 双令牌、拦截器 + ThreadLocal 身份传递，
新增了**管理端自助注册**、**三体主题登录/注册界面**和**登录成功终端页**。

---

## 一、这次实现了什么

| 端 | 功能 | 说明 |
|---|---|---|
| 管理端 | 账号密码登录 | `POST /admin/login`，BCrypt 校验，签发管理端 JWT |
| 管理端 | 自助注册 | `POST /admin/register`，新增接口，注册为 `EMPLOYEE` |
| 管理端 | 登录状态 | `GET /admin/info`，必须带管理端令牌 |
| 管理端 | 按编号查账号 | `GET /admin/employee/{id}`，必须带管理端令牌 |
| 管理端 | 员工列表（条件查询） | `GET /admin/employees`，`name` 模糊、`status` 等值，两个参数都可选（TASK 03） |
| 管理端 | 批量停用员工账号 | `POST /admin/employees/disable`，请求体 `{"ids":[2,3]}`，返回实际停用条数（TASK 04） |
| 管理端 | 退出 | `POST /admin/logout`，前端清除本地令牌 |
| 用户端 | 发送验证码 | `POST /user/sendCode`，6 位随机码，5 分钟有效，只打印到服务端控制台 |
| 用户端 | 登录 / 自动注册 | `POST /user/login`，首次登录自动写入 `user` 表 |
| 用户端 | 登录状态 | `GET /user/info`，必须带用户端令牌 |

界面：

- `index.html` 三体世界接入网关
- `admin-login.html` 管理端「智子身份核验」
- `admin-register.html` 管理端「建立智子档案」
- `admin-terminal.html` 管理端登录成功终端
- `user-login.html` 用户端「量子链路接入」
- `user-terminal.html` 用户端登录成功终端

设计元素：三日凌空、智子光球、深空星场、HUD 扫描线、青蓝霓虹。
所有背景与光效均由 CSS / Canvas 绘制，不依赖外部图片或 CDN。

## 界面预览

| 三体世界接入网关 | 管理端「智子身份核验」 |
|---|---|
| ![](docs/screenshots/01_portal.png) | ![](docs/screenshots/02_admin_login.png) |

| 用户端「量子链路接入」 | 登录成功终端 |
|---|---|
| ![](docs/screenshots/06_user_login.png) | ![](docs/screenshots/08_user_terminal.png) |

---

## 二、5 分钟跑起来

### 1. 建库

确保 MySQL 已启动，然后执行：

```bash
mysql -uroot -p --default-character-set=utf8mb4 < sql/auth.sql
```

脚本会创建独立数据库 `sophon_auth`，只包含 `employee` 和 `user` 两张表。
> 注意：脚本第一行是 `DROP DATABASE IF EXISTS sophon_auth`，重复执行会清空本项目的演示数据。

### 2. 改数据库口令

打开 `src/main/resources/application.yml`，确认这两行：

```yaml
username: root
password: "123"
```

本机 MySQL 的 root 口令是 `123`；如果你的口令不同，改成自己的。

### 3. 启动

> 需要 JDK 17 或以上（推荐 JDK 21）。
> 如果 IDEA 提示 SDK 不对，在 Project Structure 里把 SDK 换成 JDK 21 即可。

方式一（IDEA）：用 IDEA 打开本目录，运行 `SophonAuthApplication`。

方式二（命令行）：

```bash
mvn -DskipTests package
java -jar target/sophon-auth.jar
```

看到下面这行说明启动成功：

```
Tomcat started on port 8090 (http)
```

### 4. 打开界面

浏览器访问：<http://localhost:8090>

---

## 三、演示账号

| 端 | 账号 / 手机号 | 密码 / 验证码 | 说明 |
|---|---|---|---|
| 管理端 | `admin` | `123456` | 超级管理员 |
| 管理端 | `manager` | `123456` | 普通员工 |
| 管理端 | `wangwu` | `123456` | 普通员工（id=3，按编号查账号的演示数据） |
| 管理端 | `disabled` | `123456` | 已停用，用来测试「账号被禁用」 |
| 用户端 | `13800001111` | 控制台随机码 | 发送验证码后到服务端控制台查看；已在测试中注册过，想演示「首次自动注册」请换一个没用过的手机号（如 `13800002222`） |

管理端自助注册：在登录页点「建立新档案」，填写账号、姓名、手机号、密钥即可。
注册成功后角色固定为 `EMPLOYEE`，不能在前端伪造成 `ADMIN`。

---

## 四、关键代码

```
src/main/java/com/sophon/takeout/
├── common/
│   ├── JwtUtil.java              双密钥签发/校验（admin-secret / user-secret）
│   ├── BaseContext.java          ThreadLocal 身份上下文
│   ├── LoginAttemptGuard.java    登录失败计数与 5 分钟锁定
│   ├── Result.java               统一响应 {code,msg,data}
│   └── GlobalExceptionHandler.java
├── config/WebMvcConfig.java      拦截器注册、BCrypt Bean、CORS
├── interceptor/
│   ├── AdminTokenInterceptor.java  管理端令牌校验
│   └── UserTokenInterceptor.java   用户端令牌校验
├── controller/
│   ├── AdminAuthController.java    登录、注册、退出、当前人、改密
│   ├── EmployeeController.java     管理员新增员工、按编号查账号、员工列表、批量停用（需令牌）
│   └── UserAuthController.java     发验证码、登录/自动注册、当前用户
├── service/
│   ├── EmployeeService.java        登录四道关卡、注册、改密
│   └── UserAuthService.java        验证码登录 + 首次自动注册
├── mapper/                          MyBatis 接口
├── entity/                          Employee、User
└── dto/ vo/                         请求参数与返回对象
```

### 统一返回码

所有接口都返回 `{code, msg, data}`，**HTTP 状态码恒为 200**，真实状态放在 `code` 里：

| code | 含义 | 典型场景 |
|---|---|---|
| `200` | 成功 | 登录成功、注册成功、验证码已发送 |
| `400` | 参数问题 | 账号/密码/手机号/验证码为空，手机号格式不对，两次密码不一致，查不到数据 |
| `4001` | 业务错误 | 密码错、验证码错、账号被禁用、重复注册、登录失败锁定 |
| `401` | 未登录 | 没带令牌或令牌失效，前端据此跳回登录页 |

400 和 4001 的分界：**用户少填/填错格式 → 400；账号和业务规则层面的失败 → 4001。**
状态码常量定义在 `Result` 里（`SUCCESS` / `PARAM_ERROR` / `UNAUTHORIZED` / `BIZ_ERROR`），
`BusinessException` 默认抛 4001，需要 400 时用 `new BusinessException(Result.PARAM_ERROR, "...")`。

### 按编号查账号（TASK 01）

课堂任务「补一个按编号查账号的接口」，5 处空这样填：

| 空 | 位置 | 填什么 | 作用 |
|---|---|---|---|
| ① | 类上 | `@RestController` | 声明控制器，方法返回值直接转 JSON |
| ② | 方法上 | `@GetMapping("/employee/{id}")` | 映射 `GET /admin/employee/{id}`（类上已有 `/admin`） |
| ③ | 参数上 | `@PathVariable` | 把 URL 路径里的 id 绑到参数，而不是 `?id=` |
| ④ | 返回值里 | `employeeService.getById(id)` | 调业务层查人 |
| ⑤ | XML 条件里 | `#{id}` | 预编译占位符，参数化查询，防 SQL 注入 |

验收（`api.http` 第 23–25 条）：

| 场景 | 期望 |
|---|---|
| `GET /admin/employee/3` 带令牌 | `code=200`，`data.username = wangwu` |
| `GET /admin/employee/999` 带令牌 | `code=200`，`data=null`（不是 500） |
| `GET /admin/employee/3` 不带令牌 | `code=401`（拦截器先拦下，Controller 不执行） |

补充：查不到账号时故意返回「成功 + data=null」，与 `/admin/info` 的「查不到 → 400」不同，
这是按本次任务的验收口径来的；密码哈希在 `EmployeeService.getById()` 里已经抹掉，响应中 `password` 恒为 null。

### 员工列表：按条件筛，也能全查（TASK 03）

课堂任务「列表要能按条件筛，也要能全查」：原来的 `where name like ...` 不传姓名就一条也查不出来，
改成「传了就筛，不传就全查」。接口 `GET /admin/employees`，类上的 `/admin` + 方法上的 `/employees`。

接口签名里两个参数前都加 `@RequestParam(required = false)`：

```java
@GetMapping("/employees")
public Result<List<Employee>> list(@RequestParam(required = false) String name,
                                   @RequestParam(required = false) Integer status) {
    return Result.success(employeeService.list(name, status));
}
```

`@RequestParam` 取的是 URL 问号后面的查询参数（`?name=王&status=1`），和取路径的 `@PathVariable` 不同；
`required = false` 让参数可以不传，不传时是 null；不写的话 Spring 会当成必填，不传直接报 400。

XML 里 3 个空这样填：

| 空 | 位置 | 填什么 | 作用 |
|---|---|---|---|
| ① | `select * from employee` 后面 | `<where>` | 有任意条件成立才输出 `where`，并自动去掉第一个条件前多余的 `and` |
| ② | 第一个条件前 | `<if test="name != null and name != ''">` | 传了姓名才拼模糊匹配条件 |
| ③ | 两个 `</if>` 后面 | `</where>` | 关闭 `<where>`，后面接 `order by id` |

```xml
<select id="list" resultType="com.sophon.takeout.entity.Employee">
    select * from employee
    <where>
        <if test="name != null and name != ''">
            and name like concat('%', #{name}, '%')
        </if>
        <if test="status != null">
            and status = #{status}
        </if>
    </where>
    order by id
</select>
```

四种组合验收（`api.http` 第 26–32 条）：

| 请求 | 期望 |
|---|---|
| `GET /admin/employees`（都不传） | 全部员工（初始脚本共 4 条：admin、manager、wangwu、disabled） |
| `GET /admin/employees?name=王` | 只返回姓名含「王」的账号（初始数据下是 wangwu） |
| `GET /admin/employees?status=0` | 只返回停用账号（初始数据下是 disabled） |
| `GET /admin/employees?name=王&status=1` | 两个条件同时生效（初始数据下只返回 wangwu） |
| `GET /admin/employees?name=王&status=0` | `code=200`，`data=[]` |
| `GET /admin/employees` 不带令牌 | `code=401` |

补充：返回前 `EmployeeService.list()` 会把每个员工的 `password` 哈希抹成 null，列表不会泄露密码；
`name` 传空串或纯空格会按「没传」处理；`concat('%', #{name}, '%')` 用预编译占位符，不拼字符串，防 SQL 注入。

### 批量停用员工账号（TASK 04）

课堂任务「做一个批量停用的接口」：一次请求把多个账号的 `status` 改成 `0`（停用）。
接口 `POST /admin/employees/disable`，请求体 `{"ids": [2, 3]}`，返回 `data` = 实际停用的账号数量。

Controller 里用 `@RequestBody` 把 JSON 转成 `EmployeeDisableDTO`（`ids` 字段是 `List<Long>`），
再用 `BaseContext.getCurrentId()` 拿到当前登录管理员自己的 id 传给 Service：

```java
@PostMapping("/employees/disable")
public Result<Integer> batchDisable(@RequestBody EmployeeDisableDTO dto) {
    int count = employeeService.batchDisable(dto.getIds(), BaseContext.getCurrentId());
    return Result.success("已停用 " + count + " 个账号", count);
}
```

XML 里用 `<foreach>` 把 id 列表展开成 `in (?, ?, ?)`，每个值仍是预编译占位符：

```xml
<update id="batchDisable">
    update employee
    set status = 0, update_time = now()
    where id in
    <foreach collection="ids" item="id" open="(" separator="," close=")">
        #{id}
    </foreach>
    and status &lt;&gt; 0
</update>
```

三条规则：

1. `ids` 为空（没传字段、空数组、含 null）→ `code=400`「请选择要停用的账号」。
2. `ids` 里包含当前登录的管理员自己 → `code=4001`「不能停用当前登录账号」，**整批不执行**，防止把自己锁在门外。
3. `and status <> 0` + Service 里去重：已经是停用的账号不重复计数，重复传同一个 id 也只算一次；
   返回的 `data` 是实际从启用变为停用的条数，查不到的 id 自动忽略。

验收（`api.http` 第 33.1–40 条）：先在本地演示环境执行第 33.1–33.3 条，确认整批拒绝前后 manager 的 `status` 都是 `1`，再执行会实际停用账号的第 34 条。

| 请求 | 期望 |
|---|---|
| `{"ids":[1,2]}`（自己 + 仍启用的 manager） | `code=4001`，整批不执行，manager 的 `status` 仍为 `1` |
| 带令牌 `{"ids":[2,3]}`（manager、wangwu） | `code=200`，`data=2`，两账号 `status=0`，随后登录返回 4001「该账号已被禁用」 |
| 再次 `{"ids":[2,3]}` | `code=200`，`data=0`（不重复计数） |
| `{"ids":[1]}`（当前登录的 admin） | `code=4001`「不能停用当前登录账号」 |
| `{"ids":[]}` 或 `{}` | `code=400`「请选择要停用的账号」 |
| `{"ids":[null]}` | `code=400`「账号编号不能为空」 |
| 不带令牌 | `code=401` |

补充：测试完想恢复演示数据，执行 `UPDATE employee SET status = 1 WHERE id IN (2, 3);` 即可。

### 认证链路（一次登录发生了什么）

1. 前端把账号、密码 POST 到 `/admin/login`
2. `LoginAttemptGuard` 先检查账号是否在锁定期：5 分钟内失败 5 次会锁 5 分钟
3. `EmployeeService.login()` 依次检查：账号存在 → 密码匹配 → 账号启用；失败会累计次数，成功则清零
4. `JwtUtil.createAdminToken()` 用管理端密钥签发 JWT
5. 前端把 token 存进 `localStorage`，之后每个请求带 `token` 头
6. `AdminTokenInterceptor` 验签，把 id 写进 `BaseContext`
7. Controller / Service 通过 `BaseContext.getCurrentId()` 取当前用户

### 安全设计

- 密码：BCrypt 加盐哈希，数据库只存 `$2a$10$...` 密文
- 验证码：6 位 `SecureRandom` 随机生成，5 分钟过期，校验通过后立即删除，不再返回给前端
- 登录失败：账号不存在与密码错误统一提示「账号或密码错误」，防止账号枚举
- 失败锁定：同一账号 5 分钟内失败 5 次锁定 5 分钟，锁定期内正确密码也拒绝；登录成功清零
- 双密钥：管理端令牌不能调用户端接口，用户端令牌不能调管理端接口
- 唯一索引：`employee.username`、`user.phone` 由数据库兜底，防止并发重复注册
- ThreadLocal：请求结束在 `afterCompletion` 中 `clear()`，避免线程复用越权

---

## 五、作业说明

- 第二十次作业：在注册登录模块上完成教学源码第五节的**练习 1、2**——验证码改成真随机、管理端登录失败锁定。
- 验证码现在由服务端随机生成，并打印到控制台代替短信；接入真实短信服务时替换 `UserAuthService.sendCode()` 即可。
- 本次仍只做**注册 + 登录**，没有继续做菜品、套餐、订单等业务。
- `/admin/register` 是为了课堂演示开放的自助注册；真实管理系统中，员工账号通常应由管理员开通，或增加邀请码/审批。
- 作业文档：随作业另行提交，不在本仓库内。

---

## 六、和老师源码的关系

本项目由老师提供的 `注册登录教学源码` 改造而来：

| 改动 | 说明 |
|---|---|
| 包名 | `com.shiguang.takeout` → `com.sophon.takeout` |
| 项目名 | `auth-demo` → `sophon-auth` |
| 数据库 | `takeout_auth` → `sophon_auth` |
| 品牌 | 时光外卖 → 智子外卖 · SOPHON EATS |
| 新增 | `POST /admin/register` 自助注册接口 |
| 新增 | 6 个三体主题静态页面 + 公共 CSS/JS |
| 调整 | 用户首次登录自动生成的昵称前缀改为「智子用户」 |
| 练习 1 | 用户端验证码改为 6 位随机、5 分钟有效、一次性使用，不返回前端 |
| 练习 2 | 管理端登录失败 5 次锁定 5 分钟，成功后清零 |
| TASK 01 | 新增 `GET /admin/employee/{id}` 按编号查账号（`@PathVariable`） |
| TASK 03 | 新增 `GET /admin/employees` 员工列表明细条件查询（`@RequestParam(required = false)` + `<where>`/`<if>`） |
| TASK 04 | 新增 `POST /admin/employees/disable` 批量停用接口（`@RequestBody` + `<foreach>`，不能停用自己） |

原有认证逻辑（BCrypt、JWT 双密钥、拦截器、ThreadLocal、唯一索引）保持不变。
