package com.knowledgegraph.common;


public enum ResultCode {
    SUCCESS(200, "success"),
    ERROR(500, "服务器内部错误"),
    UNAUTHORIZED(401, "未登录或 token 已失效"),
    PARAM_ERROR(400, "参数错误"),
    USER_EXIST(1001, "用户名已存在"),
    USER_NOT_EXIST(1002, "用户不存在"),
    PASSWORD_ERROR(1003, "密码错误"),
    FILE_TYPE_NOT_SUPPORT(1004, "暂不支持该文件类型，目前仅支持 PDF / DOCX"),
    ANALYSIS_NOT_EXIST(1006, "该材料还没有分析结果，请先建图谱"),
    MATERIAL_NOT_EXIST(1005, "材料不存在"),
    QUESTION_GENERATE_EMPTY(1007, "模型未返回有效题目，请重试"),
    QUESTION_NOT_EXIST(1008, "题目不存在"),
    RECOMMEND_FAILED(1009, "推荐生成失败：模型未给出可用结果");


    private  final int code;
    private final String message;
    ResultCode(int code,String message){
        this.code=code;
        this.message=message;

    }
    public int getCode(){return code;}
    public String getMessage (){return message;}
}
