package com.lans.scm.controller.servicedesk;

import com.lans.scm.servicedesk.ServiceDomainException;
import com.lans.scm.servicedesk.ServiceForbiddenException;
import com.lans.scm.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 只处理服务管理的控制器。一律返回 HTTP 200:前端只在 200 时读取 msg。
 * 不把异常原文、SQL 或堆栈返回给前端
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.lans.scm.controller.servicedesk")
public class ServiceDeskExceptionHandler {

    @ExceptionHandler(ServiceForbiddenException.class)
    public Result forbidden(ServiceForbiddenException e) {
        Result result = Result.error(e.getMessage());
        result.setCode(403);
        return result;
    }

    @ExceptionHandler(ServiceDomainException.class)
    public Result domain(ServiceDomainException e) {
        return Result.error(e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, BindException.class,
            HttpMediaTypeNotSupportedException.class})
    public Result badRequest(Exception e) {
        log.warn("服务管理请求参数错误: {}", e.getMessage());
        return Result.error("请求参数格式不正确");
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    public Result concurrency(ConcurrencyFailureException e) {
        log.warn("服务管理并发冲突", e);
        return Result.error("操作冲突，请重试");
    }

    @ExceptionHandler(Exception.class)
    public Result unexpected(Exception e) {
        log.error("服务管理接口出错", e);
        return Result.error("系统繁忙，请稍后重试");
    }
}
