package com.knowledgegraph.interceptor;

import com.knowledgegraph.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;

public class JwtInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;

    // 构造器注入 JwtUtil
    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,Object handler)throws Exception{// 1. 从请求头取 token（约定用 "Authorization" 这个头）
        String token = request.getHeader("Authorization");

        // 2. 没带 token → 拦下，返回 401
        if (token == null || token.isEmpty()) {
            response.setStatus(401);
            return false;          // false = 不放行
        }

        // 3. token 无效（过期/伪造）→ 同样拦下 401
        if (!jwtUtil.validateToken(token)) {
            response.setStatus(401);
            return false;
        }

        // 4. 解析出 username（顺便验证能解出来）
        String username = jwtUtil.getUsernameFromToken(token);
        if (username == null) {
            response.setStatus(401);
            return false;
        }

        // 5. （可选）把 username 存进请求，后面 controller 能取
        request.setAttribute("username", username);
        Long UserId=jwtUtil.getUserIdFromToken(token);
        request.setAttribute("userId", UserId);



        // 6. 全部通过，放行
        return true;

    }
}
