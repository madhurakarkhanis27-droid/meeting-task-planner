package com.meetingtaskpanner_backend.util;

import jakarta.servlet.http.HttpServletRequest;

public final class IpAddressUtils {

    private static final String[] IP_HEADERS = {
        "X-Forwarded-For",
        "X-Real-IP",
        "Proxy-Client-IP",
        "WL-Proxy-Client-IP",
        "HTTP_X_FORWARDED_FOR",
        "HTTP_X_REAL_IP"
    };

    private IpAddressUtils() {
    }

    public static String resolveClientIp(HttpServletRequest request) {
        for (String header : IP_HEADERS) {
            String value = request.getHeader(header);
            if (value == null || value.isBlank() || "unknown".equalsIgnoreCase(value)) {
                continue;
            }

            String firstIp = value.split(",")[0].trim();
            if (!firstIp.isEmpty()) {
                return firstIp;
            }
        }

        return request.getRemoteAddr();
    }
}
