# 异常处理机制说明文档

> 工程：`knowledge-graph-backend`
> 包路径：`com.knowledgegraph`
> 生成日期：2026-09-10
> 涉及文件：
> - `exception/BusinessException.java`
> - `handler/GlobalExceptionHandler.java`
> - `service/impl/UserServiceImp.java`

---

## 一、BusinessException 与 GlobalExceptionHandler 的区别

一句话：**BusinessException 是"抛出去的信号"，GlobalExceptionHandler 是"接住信号并翻译的地方"**。它们是一个机制的两半：抛 → 接。

### 1. BusinessException（异常类，数据载体）

```java
package com.knowledgegraph.exception;

import com.knowledgegraph.common.ResultCode;

public class BusinessException extends RuntimeException {
    private final Integer code;

    public BusinessException(ResultCode rc) {
        super(rc.getMessage());      // 把 ResultCode 的 message 交给父类存着
        this.code = rc.getCode();     // 把错误码（如 1001）存下来
    }

    public Integer getCode() {
        return code;
    }
}
```

- 是一个 `RuntimeException` 子类，**本身不返回任何东西**，只负责把"出错了 + 错误码 + 错误信息"带着往上冒。
- 在 service 里**主动抛出**：

```java
// UserServiceImp.register(...)
User exist = this.getOne(qw);
if (exist != null) {
    throw new BusinessException(ResultCode.USER_EXIST);   // 用户名已存在
}
```

### 2. GlobalExceptionHandler（处理器，转换点）

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handlerbiz(BusinessException bize) {
        return Result.error(bize.getCode(), bize.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception ex) {
        return Result.error(500, "发生错误");
    }
}
```

- 用 `@RestControllerAdvice` + `@ExceptionHandler` 声明"**凡是 BusinessException 类型的异常都归我管**"。
- 它把异常翻译成前端能懂的统一 JSON（带正确的业务码）：

```json
{ "code": 1001, "message": "用户名已存在", "data": null }
```

### 3. 两者如何协作（完整流转）

```
service 里:
  throw new BusinessException(ResultCode.USER_EXIST)
        ↓ 异常向上冒泡（Spring 不让它直接炸给前端）
GlobalExceptionHandler 接住:
  @ExceptionHandler(BusinessException.class) → Result.error(1001, "用户名已存在")
        ↓
前端收到统一 Result 结构
```

| 维度 | BusinessException | GlobalExceptionHandler |
|------|-------------------|------------------------|
| 角色 | 信号源（抛） | 接收站（接） |
| 在哪写 | service 业务逻辑里 `throw` | 全局一处集中处理 |
| 干什么 | 携带 code + message 往上冒 | 把异常转成 `Result` 返回前端 |
| 不写会怎样 | 没有信号源，handler 接空气 | 异常冒到顶层，Spring 返回 500 白页 |

> **为什么两个都要**：只留异常类 → 没人接，返回 500；只留 handler → 没有信号源，无意义。分工是：业务代码只管 `throw`，响应格式全交给 handler。

### 4. 多个 handler 的优先级

`@ExceptionHandler` 遵循**更具体的异常优先**：
- `BusinessException` 被专门的 `handlerbiz` 接住 → 返回正确业务码（1001/1002/1003）。
- 其它意外异常（不属于 BusinessException）才落到兜底 `handleOther` → 返回 500。

两者不冲突，层层兜底。

---

## 二、RuntimeException 详细说明

### 1. 在 Java 异常体系中的位置

```
Throwable
 ├─ Error            （严重错误，如 OutOfMemoryError，程序无法恢复）
 └─ Exception
     ├─ RuntimeException        ← 非受检（unchecked）
     └─ 其它 Exception（如 IOException） ← 受检（checked）
```

### 2. 本质特征：编译器不检查（unchecked）

- **受检异常**（如 `IOException`）：编译器**强制**你要么 `try-catch`，要么方法签名写 `throws`，不处理就**编不过**。
- **RuntimeException**：编译器**不强制**处理。它确实都是程序"运行起来之后"才触发的，但核心区别是：**编译期不检查**。

所以"运行时产生的异常"这个描述对，但 RuntimeException 的关键身份是 **"非受检异常"**——而不是"只在运行时发生"（事实上所有异常都是运行时才发生）。

### 3. 常见的 RuntimeException（认个脸）

| 异常 | 触发场景 |
|------|----------|
| `NullPointerException` | 调用了 null 对象的方法/字段 |
| `ArrayIndexOutOfBoundsException` | 数组下标越界 |
| `IllegalArgumentException` | 传入不合法参数（JwtUtil 里 catch 过它） |
| `ClassCastException` | 类型强制转换失败 |
| `ArithmeticException` | 除零等算术错误 |

### 4. 为什么我们的 BusinessException 继承 RuntimeException

```java
public class BusinessException extends RuntimeException { ... }
```

这是**有意为之**，带来两个好处：

1. **service 方法不用写 `throws`**
   `UserServiceImp.register()` 里直接 `throw new BusinessException(...)`，方法签名无需声明 `throws BusinessException`，调用方也无需强制 try-catch。

2. **异常一路冒泡，全局 handler 统一接**
   不管在 service 哪一层抛出，Spring 都会把异常传到 `GlobalExceptionHandler` 的 `@ExceptionHandler(BusinessException.class)` 处，转成统一 `Result`。我们**不必在每个 controller 方法里都包 try-catch**。

> 如果改成继承普通 `Exception`（受检），那每个调用 `userService.register()` 的地方都得 `try-catch` 或 `throws`，代码会非常啰嗦——这正是用 RuntimeException 想避免的。

### 5. 一句话总结

**RuntimeException = 编译器不强迫你处理的异常；让 BusinessException 继承它，是为了"抛出后一路冒泡到全局 handler 统一处理"，避免到处写 try-catch。**

---

## 三、本工程异常处理速查

| 场景 | 抛什么 | 前端收到 |
|------|--------|----------|
| 用户名已存在 | `BusinessException(USER_EXIST)` | `code:1001, "用户名已存在"` |
| 用户不存在 | `BusinessException(USER_NOT_EXIST)` | `code:1002, "用户不存在"` |
| 密码错误 | `BusinessException(PASSWORD_ERROR)` | `code:1003, "密码错误"` |
| 其它未知异常 | 自动落到 `Exception.class` 兜底 | `code:500, "发生错误"` |
| 参数校验失败（@Valid） | Spring 抛 `MethodArgumentNotValidException` | 需另加 handler 才能返回友好提示 |
