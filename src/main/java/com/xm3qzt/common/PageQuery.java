package com.xm3qzt.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页查询基类
 */
@Data
public class PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页码 */
    private long current = 1;

    /** 每页条数 */
    private long size = 10;

}
