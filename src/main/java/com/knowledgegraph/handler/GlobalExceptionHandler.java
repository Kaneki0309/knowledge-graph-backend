package com.knowledgegraph.handler;
import com.knowledgegraph.common.Result;
import com.knowledgegraph.exception.BusinessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result <Void> handlerbiz (BusinessException bize){
        return Result.error(bize.getCode(), bize.getMessage());
    }
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception ex){
        return Result.error(500,"发生错误");
    }


}
