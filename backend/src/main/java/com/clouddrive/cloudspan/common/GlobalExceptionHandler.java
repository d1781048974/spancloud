package com.clouddrive.cloudspan.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 全局异常处理器
 *
 * 作用：拦截所有 Controller 抛出的异常，统一转成 Result 格式返回
 *
 * 不加这个类 → 异常会返回 Spring 默认的英文错误页面，和我们的 JSON 格式不统一
 * 加了这个类 → 所有异常都返回 { "code": xxx, "msg": "xxx", "data": null }
 *
 * 整个项目只需要这一个异常处理类，所有 Controller 的异常都会走到这里
 */
@Slf4j  // Lombok 日志注解，等价于 log = LoggerFactory.getLogger(...)
@RestControllerAdvice  // 拦截所有 @RestController 的异常
public class GlobalExceptionHandler {

    /**
     * 处理文件上传超过大小限制
     * 当你上传超过 10MB 的文件时触发
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过大小限制: {}", e.getMessage());
        return Result.fail(413, "文件大小超出限制，单个文件最大10MB");
    }

    /**
     * 处理空指针异常
     * 比如在未登录时访问 /api/user/info，request.getAttribute("userId") 为 null
     */
    @ExceptionHandler(NullPointerException.class)
    public Result<?> handleNullPointer(NullPointerException e) {
        log.error("空指针异常", e);
        return Result.fail(500, "服务器内部错误：空指针");
    }

    /**
     * 处理非法参数异常
     * 比如参数类型不对、参数值不合法
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<?> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("参数异常: {}", e.getMessage());
        return Result.fail(400, e.getMessage());
    }

    /**
     * 兜底：处理所有上面没覆盖到的异常
     * 避免未知异常直接暴露英文堆栈给前端
     */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        log.error("未知异常", e);
        return Result.fail(500, "服务器内部错误：" + e.getMessage());
    }
}