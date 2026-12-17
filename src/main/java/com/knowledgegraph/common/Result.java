package com.knowledgegraph.common;

public record  Result <T>(int code,String message,T data) {
    public static <T> Result<T> success(T data){
        return new Result<>(200,"success",data);
    }
    public static <T> Result<T> error(int code,String message){
        return new Result<>(code,message,null);
    }
}

