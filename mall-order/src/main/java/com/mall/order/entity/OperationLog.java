package com.mall.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 操作日志实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_operation_log")
public class OperationLog extends BaseEntity {

    /** 操作模块 */
    private String module;

    /** 操作类型 */
    private String operation;

    /** 请求方法 */
    private String method;

    /** 请求URL */
    private String url;

    /** 请求参数 */
    private String params;

    /** 操作人ID */
    private Long userId;

    /** 操作人用户名 */
    private String username;

    /** IP地址 */
    private String ip;

    /** 执行耗时(ms) */
    private Long duration;

    /** 响应状态 0-失败 1-成功 */
    private Integer status;

    /** 错误信息 */
    private String errorMsg;
}
