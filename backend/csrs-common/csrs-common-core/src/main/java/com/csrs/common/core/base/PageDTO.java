package com.csrs.common.core.base;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 通用分页请求 DTO
 * <p>提供统一的 pageNum / pageSize 参数，所有分页查询接口可使用或继承。</p>
 *
 * @author CSRS Team
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页码（从 1 开始） */
    private Integer pageNum = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    public static PageDTO of(int pageNum, int pageSize) {
        return new PageDTO(pageNum, pageSize);
    }
}
