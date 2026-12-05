package com.ruoyi.clock.controller;

import com.ruoyi.clock.common.ErrorCode;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;

/**
 * ClockCenter 控制器基类：把 ClockCenter 错误码（0 成功）转换为若依 AjaxResult。
 *
 * @author clockcenter
 */
public class ClockBaseController extends BaseController
{
    /** 无数据结果的转换（code=0 → success）。 */
    protected AjaxResult result(int code)
    {
        return code == ErrorCode.OK ? success() : error(ErrorCode.getMessage(code));
    }

    /** 带数据结果的转换（code=0 → success(data)，否则 error(错误信息)）。 */
    protected <T> AjaxResult result(T data, int code)
    {
        return code == ErrorCode.OK ? success(data) : error(ErrorCode.getMessage(code));
    }
}
