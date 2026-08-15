package com.soportespagos.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class IpAddressResolver {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final int MAX_IP_LENGTH = 45;

    private final boolean trustForwardedHeaders;

    public IpAddressResolver(@Value("${app.proxy.trust-forwarded-headers:false}") boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }

    public String resolve(HttpServletRequest request) {
        if (trustForwardedHeaders) {
            String forwardedFor = request.getHeader(X_FORWARDED_FOR);
            String candidate = firstForwardedIp(forwardedFor);
            if (isValidIpValue(candidate)) {
                return candidate;
            }
        }

        String remoteAddress = request.getRemoteAddr();
        return isValidIpValue(remoteAddress) ? remoteAddress : null;
    }

    private String firstForwardedIp(String forwardedFor) {
        if (!StringUtils.hasText(forwardedFor)) {
            return null;
        }
        return forwardedFor.split(",")[0].trim();
    }

    private boolean isValidIpValue(String value) {
        return StringUtils.hasText(value)
                && value.length() <= MAX_IP_LENGTH
                && !value.contains("\r")
                && !value.contains("\n");
    }
}
