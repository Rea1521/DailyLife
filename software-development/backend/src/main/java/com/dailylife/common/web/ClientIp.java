package com.dailylife.common.web;

import jakarta.servlet.http.HttpServletRequest;

/** Client IP; with server.forward-headers-strategy=framework the proxy's X-Forwarded-For is already applied. */
public final class ClientIp {

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
