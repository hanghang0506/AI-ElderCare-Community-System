package com.example.oldcaresys.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientIpUtilTest {

    @Test
    void localProxyUsesOriginalLanClientAddress() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "192.168.110.23");

        assertEquals("192.168.110.23", ClientIpUtil.getClientIp(request));
    }

    @Test
    void localProxyUsesFirstForwardedAddress() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("::1");
        request.addHeader("X-Forwarded-For", "192.168.110.24, 127.0.0.1");

        assertEquals("192.168.110.24", ClientIpUtil.getClientIp(request));
    }

    @Test
    void directClientCannotForgeForwardedAddress() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.168.110.25");
        request.addHeader("X-Forwarded-For", "8.8.8.8");

        assertEquals("192.168.110.25", ClientIpUtil.getClientIp(request));
    }
}
