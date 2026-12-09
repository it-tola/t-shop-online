package com.it_tola.tola_store.util;

import jakarta.servlet.http.HttpServletRequest;

public final class DeviceUtil {

    private DeviceUtil() {
    }

    /**
     * Extracts the real client IP address from various reverse proxies and headers.
     */
    public static String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return "Unknown IP";
        }

        String[] headers = {
                "CF-Connecting-IP",     // Cloudflare
                "X-Forwarded-For",      // Standard proxy
                "X-Real-IP",            // Nginx
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP",
                "HTTP_X_FORWARDED_FOR",
                "HTTP_CLIENT_IP"
        };

        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isBlank() && !"unknown".equalsIgnoreCase(ip.trim())) {
                String clientIp = ip.split(",")[0].trim();
                return clientIp.length() > 100 ? clientIp.substring(0, 100) : clientIp;
            }
        }

        String remoteAddr = request.getRemoteAddr();
        if (remoteAddr != null && !remoteAddr.isBlank()) {
            String clientIp = remoteAddr.trim();
            return clientIp.length() > 100 ? clientIp.substring(0, 100) : clientIp;
        }
        return "Unknown IP";
    }

    /**
     * Extracts a human-readable device name from custom headers or the User-Agent header.
     */
    public static String extractDeviceName(HttpServletRequest request) {
        if (request == null) {
            return "Unknown Device";
        }

        // 1. Check custom headers if frontend (Vue/SPA/Mobile) provides it
        String customDevice = request.getHeader("X-Device-Name");
        if (customDevice == null || customDevice.isBlank()) {
            customDevice = request.getHeader("Device-Name");
        }
        if (customDevice != null && !customDevice.isBlank()) {
            String resolved = customDevice.trim();
            return resolved.length() > 255 ? resolved.substring(0, 255) : resolved;
        }

        // 2. Parse User-Agent
        String userAgent = request.getHeader("User-Agent");
        String resolved = parseUserAgent(userAgent);
        return resolved != null && resolved.length() > 255 ? resolved.substring(0, 255) : resolved;
    }

    /**
     * Parses standard User-Agent header into a clean OS - Browser label.
     */
    public static String parseUserAgent(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown Device";
        }

        String ua = userAgent;

        if (ua.contains("PostmanRuntime")) {
            return "Postman Client";
        }
        if (ua.contains("curl")) {
            return "cURL Client";
        }

        // Detect OS / Hardware
        String os = "Unknown OS";
        if (ua.contains("iPhone")) {
            os = "iPhone (iOS)";
        } else if (ua.contains("iPad")) {
            os = "iPad (iPadOS)";
        } else if (ua.contains("Android")) {
            int androidIdx = ua.indexOf("Android");
            int endParen = ua.indexOf(")", androidIdx);
            if (endParen > androidIdx) {
                String sub = ua.substring(androidIdx, endParen);
                String[] parts = sub.split(";");
                if (parts.length > 1) {
                    os = "Android (" + parts[parts.length - 1].trim() + ")";
                } else {
                    os = "Android";
                }
            } else {
                os = "Android";
            }
        } else if (ua.contains("Windows NT 10.0") || ua.contains("Windows NT 11.0")) {
            os = "Windows 10/11";
        } else if (ua.contains("Windows")) {
            os = "Windows";
        } else if (ua.contains("Macintosh") || ua.contains("Mac OS X")) {
            os = "macOS";
        } else if (ua.contains("Linux")) {
            os = "Linux";
        }

        // Detect Browser
        String browser = "Browser";
        if (ua.contains("Edg/")) {
            browser = "Edge";
        } else if (ua.contains("Chrome/") && !ua.contains("Edg/")) {
            browser = "Chrome";
        } else if (ua.contains("Safari/") && !ua.contains("Chrome/")) {
            browser = "Safari";
        } else if (ua.contains("Firefox/")) {
            browser = "Firefox";
        } else if (ua.contains("Opera/") || ua.contains("OPR/")) {
            browser = "Opera";
        }

        return os + " - " + browser;
    }
}

