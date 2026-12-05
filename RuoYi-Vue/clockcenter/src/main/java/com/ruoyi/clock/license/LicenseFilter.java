package com.ruoyi.clock.license;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 授权校验过滤器。
 *
 * <p>必须运行在 Spring Security 之前（Security 的 FilterChainProxy 默认 order = -100，
 * 未登录会直接返回 401，MVC 拦截器根本执行不到），因此这里用 HIGHEST_PRECEDENCE。</p>
 *
 * <p>授权过期时，非白名单请求直接返回 code=9999；白名单（屏端 /clock/** 等）照常放行。</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LicenseFilter extends OncePerRequestFilter
{
    private static final Logger log = LoggerFactory.getLogger(LicenseFilter.class);

    private final LicenseService licenseService;

    public LicenseFilter(LicenseService licenseService)
    {
        this.licenseService = licenseService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException
    {
        String uri = request.getRequestURI();
        if (isWhitelisted(uri) || licenseService.isValid())
        {
            chain.doFilter(request, response);
            return;
        }
        log.warn("[license] blocked {} (expired or no key)", uri);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":9999,\"msg\":\"软件授权已到期，请重新激活\",\"data\":null}");
    }

    /**
     * 白名单：到期后仍需可用的路径。
     * <p>/clock/** 覆盖屏端全部能力（心跳、命令轮询、模板、传感器、固件），
     * 用前缀通配避免以后新增接口漏配导致屏异常。</p>
     */
    private boolean isWhitelisted(String uri)
    {
        return uri.startsWith("/license/")
                || uri.startsWith("/clock/")
                || uri.startsWith("/login")
                || uri.startsWith("/captchaImage")
                || uri.startsWith("/logout")
                || uri.startsWith("/profile/")
                || uri.startsWith("/error")
                || uri.startsWith("/favicon.ico");
    }
}
