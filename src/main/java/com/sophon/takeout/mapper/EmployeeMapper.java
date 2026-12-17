package com.sophon.takeout.mapper;

import com.sophon.takeout.entity.Employee;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 员工账号数据访问
 *
 * MyBatis 的写法：接口只声明方法，SQL 写在 resources/mapper/EmployeeMapper.xml 里。
 * 两者的对应关系靠「namespace = 接口全限定名」+「id = 方法名」。
 *
 * @Param("username") 的作用：把参数以 username 这个名字传给 XML 里的 #{username}。
 * 单个参数时可以省略，多个参数时必须加，否则 XML 里只能用 param1/param2。
 */
public interface EmployeeMapper {

    /** 按登录账号查（登录的第一步） */
    Employee getByUsername(@Param("username") String username);

    /** 按 id 查（拿到令牌后查当前登录人信息） */
    Employee getById(@Param("id") Long id);

    /** 员工列表：name / status 都可为空，为空表示不按这个条件筛（TASK 03） */
    List<Employee> list(@Param("name") String name, @Param("status") Integer status);

    /** 新增账号，注册时把 BCrypt 哈希写进去 */
    int insert(Employee employee);

    /** 动态更新，只更新传了值的字段（改密码时只传 id + password） */
    int update(Employee employee);

    /** 批量停用：把 ids 里状态为启用的账号统一改成 status=0，返回实际停用条数（TASK 04） */
    int batchDisable(@Param("ids") List<Long> ids);

    /** 统计同名账号数量，用于注册时的账号查重 */
    int countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);
}
