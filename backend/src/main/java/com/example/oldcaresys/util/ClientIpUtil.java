package com.example.oldcaresys.util;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** 客户端 IP 获取工具，兼容后续通过 Nginx 反向代理部署。 */
public final class ClientIpUtil {

    private ClientIpUtil() {
    }

    public static String getClientIp(HttpServletRequest request) {
        String remoteAddress = normalize(request.getRemoteAddr());
        // 当前 Vite/Nginx 与后端部署在同一台机器：只有本机代理传来的头才可信。
        // 直接访问 8080 的客户端即使伪造 X-Forwarded-For，也仍按其连接地址限流。
        if (isLoopback(remoteAddress)) {
            String forwardedFor = firstForwardedAddress(request.getHeader("X-Forwarded-For"));
            if (forwardedFor != null) {
                return normalize(forwardedFor);
            }

            String realIp = usable(request.getHeader("X-Real-IP"));
            if (realIp != null) {
                return normalize(realIp);
            }
        }
        return remoteAddress;
    }

    private static String firstForwardedAddress(String value) {
        if (value == null) {
            return null;
        }
        return usable(value.split(",", 2)[0]);
    }

    private static String usable(String value) {
        if (value == null || value.isBlank() || "unknown".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return value.trim();
    }

    private static boolean isLoopback(String value) {
        try {
            return InetAddress.getByName(value).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    /** 把 ::ffff:192.168.1.10 等 IPv4 映射地址统一成稳定的 Redis Key。 */
    private static String normalize(String value) {
        String usable = usable(value);
        if (usable == null) {
            return "unknown";
        }
        try {
            return InetAddress.getByName(usable).getHostAddress();
        } catch (UnknownHostException e) {
            return usable;
        }
    }
}
