# util 包方法注解文档

> 对应工程：`knowledge-graph-backend`
> 包路径：`com.knowledgegraph.util`
> 生成日期：2026-09-09
> 涵盖类：`JwtUtil`、`PasswordUtil`

---

## 一、JwtUtil（JWT 令牌工具）

**作用**：签发 / 解析 / 校验 JWT。token 为三段式 `header.payload.signature`，自包含信息，后端无状态鉴权。

**依赖**：`jjwt-api` / `jjwt-impl` / `jjwt-jackson` 0.12.6

**配置来源**（`application.yml`）：
```yaml
jwt:
  secret: ${JWT_SECRET}    # ≥32 字符；真值不入库，见本地 application-local.yml
  expiration: 86400000     # 24 小时，单位毫秒
```

### 字段

| 字段 | 类型 | 注入方式 | 说明 |
|------|------|----------|------|
| `secret` | `String` | `@Value("${jwt.secret}")` | JWT 对称密钥字符串，签发与验签共用同一把 |
| `expiration` | `long` | `@Value("${jwt.expiration}")` | 令牌有效期，单位毫秒 |

### 方法逐一注解

#### ① `generateToken(String username)` — 签发 token

```java
public String generateToken(String username){
    SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    Date now = new Date();
    return Jwts.builder().subject(username).issuedAt(now)
            .expiration(new Date(now.getTime() + expiration))
            .signWith(key).compact();
}
```

| 调用的方法 | 所属类 | 作用 |
|-----------|--------|------|
| `Keys.hmacShaKeyFor(byte[])` | `io.jsonwebtoken.security.Keys` | 将 secret 字节数组转成 HMAC-SHA256 `SecretKey`；secret 长度须 ≥32 字节，否则抛 `WeakKeyException` |
| `secret.getBytes(StandardCharsets.UTF_8)` | `java.lang.String` | 将 secret 字符串按 UTF-8 编码为字节数组 |
| `new Date()` | `java.util.Date` | 构造当前时间 |
| `Jwts.builder()` | `io.jsonwebtoken.Jwts` | 创建 JWT 构建器（`JwtBuilder`） |
| `.subject(username)` | `JwtBuilder` | 设置 payload 的 `sub`（主题）字段，这里存用户名 |
| `.issuedAt(now)` | `JwtBuilder` | 设置 `iat`（签发时间） |
| `.expiration(new Date(now.getTime() + expiration))` | `JwtBuilder` | 设置 `exp`（过期时间）= 当前时间 + 配置的有效期毫秒数 |
| `.signWith(key)` | `JwtBuilder` | 用密钥签名，算法按 key 类型自动推断为 HS256 |
| `.compact()` | `JwtBuilder` | 序列化为 `xxx.yyy.zzz` 形式的 token 字符串 |

**返回**：签名后的 JWT 字符串。

---

#### ② `getUsernameFromToken(String token)` — 取用户名

```java
public String getUsernameFromToken(String token){
    try {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token);
        return jws.getPayload().getSubject();
    } catch (JwtException | IllegalArgumentException e) {
        return null;
    }
}
```

| 调用的方法 | 所属类 | 作用 |
|-----------|--------|------|
| `Jwts.parser()` | `io.jsonwebtoken.Jwts` | 创建解析器构造器 |
| `.verifyWith(key)` | `JwtParser` | 指定验签密钥 |
| `.build()` | `JwtParser` | 生成可用的解析器实例 |
| `.parseSignedClaims(token)` | `JwtParser` | 真正验签 + 查过期，返回 `Jws<Claims>`；失败抛 `ExpiredJwtException` / `JwtException` |
| `jws.getPayload().getSubject()` | `Jws<Claims>` | 取出 payload 中的 `sub` 字段（即当初签入的用户名） |

**返回**：用户名字符串；解析失败（过期 / 伪造 / 篡改）返回 `null`，由调用方判空。

---

#### ③ `validateToken(String token)` — 校验有效性

```java
public boolean validateToken(String token){
    SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    try{
        Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token);
        return true;
    }catch (Exception e){
        return false;
    }
}
```

| 调用的方法 | 所属类 | 作用 |
|-----------|--------|------|
| 同 ② 的解析链 | `Jwts` / `JwtParser` | 执行验签 + 过期检查，**不取出任何字段** |
| `try/catch` 兜底 | — | 任何异常（过期 / 签名错 / 格式错）均返回 `false` |

**返回**：`true` 表示 token 有效，`false` 表示无效。

---

### JwtUtil 注意点

- **secret 必须 ≥32 字符**，否则 `hmacShaKeyFor` 抛 `WeakKeyException`。
- **0.12.6 API 要点**：用 `subject()` / `issuedAt()` / `expiration()` / `signWith(key)` / `verifyWith(key).build().parseSignedClaims()`，不要用老版的 `setSubject` / `setSigningKey` / `getBody()`。
- 三个方法每次都重建 key，能跑；若想优化可抽一个私有 `getSigningKey()`。
- 解析链中只有 `parseSignedClaims(token)` 这一步才真正触发验签与过期检查并抛异常。

---

## 二、PasswordUtil（BCrypt 密码工具）

**作用**：对明文密码做 BCrypt 哈希加密，并提供登录时的安全比对。

**依赖**：`spring-security-crypto`（提供 `BCryptPasswordEncoder`）

### 字段

| 字段 | 类型 | 说明 |
|------|------|------|
| `encoder` | `BCryptPasswordEncoder` | 你自己声明的对象变量，封装了 BCrypt 盐生成与哈希计算 |

> 注：`encoder` 是你 new 出来的**对象字段**，不是方法；真正的方法是它内部的 `encode()` / `matches()`，由 Spring 实现。

### 方法逐一注解

#### ① `encode(String rawPassword)` — 加密

```java
public String encode(String rawPassword) {
    return encoder.encode(rawPassword);
}
```

| 调用的方法 | 所属类 | 作用 |
|-----------|--------|------|
| `encoder.encode(rawPassword)` | `BCryptPasswordEncoder` | 将明文密码转成 BCrypt 哈希串（内置随机盐，每次结果不同）；**仅用于注册 / 改密码时存库** |

**返回**：BCrypt 哈希字符串（形如 `$2a$10$...`）。

---

#### ② `matches(String rawPassword, String encodedPassword)` — 比对

```java
public boolean matches(String rawPassword, String encodedPassword) {
    return encoder.matches(rawPassword, encodedPassword);
}
```

| 调用的方法 | 所属类 | 作用 |
|-----------|--------|------|
| `encoder.matches(raw, encoded)` | `BCryptPasswordEncoder` | 从已存哈希中取出盐，把明文再算一遍哈希后比对；**仅用于登录校验** |

**返回**：`true` 表示密码一致，`false` 表示不一致（对应 `ResultCode.PASSWORD_ERROR`）。

---

### PasswordUtil 注意点

- **`@Component` 必须有**，否则 service / controller 无法 `@Autowired` 注入。
- **`encode` 每次结果都不同**是 BCrypt 自带随机盐的正常特性，不是 bug。
- **比对只能用 `matches()`**，绝不能用 `equals` / `==` 直接比两个哈希串（因为每次加密结果不同）。
- 用法约定：
  - 注册 → `user.setPassword(passwordUtil.encode(dto.password()))`
  - 登录 → `passwordUtil.matches(dto.password(), user.getPassword())`

---

## 三、调用关系速览

```
注册流程：
  RegisterDTO → PasswordUtil.encode(明文) → 存入 users.password

登录流程：
  LoginDTO → UserMapper 查 username → PasswordUtil.matches(明文, 库内哈希)
           → 校验通过 → JwtUtil.generateToken(username) → 返回 LoginVO(token + userInfo)

鉴权流程（后续拦截器）：
  请求头带 token → JwtUtil.validateToken(token) / getUsernameFromToken(token)
```
