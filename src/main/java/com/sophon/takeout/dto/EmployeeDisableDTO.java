package com.sophon.takeout.dto;

import lombok.Data;

import java.util.List;

/**
 * 批量停用员工账号的请求体
 *
 * 前端发送的 JSON 形如：
 * {
 *   "ids": [1, 2, 3]
 * }
 *
 * 注意：请求体是 JSON，所以方法参数要加 @RequestBody 让 Spring 把 JSON 转成这个对象；
 * 和列表查询用的 @RequestParam（取 ?name=xxx）不是一回事。
 */
@Data
public class EmployeeDisableDTO {

    /** 要停用的员工编号列表；为空时由 Service 返回 400 */
    private List<Long> ids;
}
