package io.github.krishnapilato.tasky;

import module java.base;
import io.javalin.http.Context;
import io.javalin.http.ForbiddenResponse;
import io.javalin.http.UnsupportedMediaTypeResponse;

final class ApiSecurity {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final Set<String> BODY_METHODS = Set.of("POST", "PUT");
    private static final Set<String> SAME_SITE = Set.of("same-origin", "none");

    void secure(Context context) {
        context.header("X-Content-Type-Options", "nosniff");
        context.header("X-Frame-Options", "DENY");
        context.header("Referrer-Policy", "no-referrer");
        context.header("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        if (!context.path().startsWith("/api/")) return;
        context.header("Cache-Control", "no-store");
        var method = context.method().name();
        if (SAFE_METHODS.contains(method)) return;
        if (!"1".equals(context.header("X-Tasky-Request"))) throw new ForbiddenResponse("Request not allowed");
        var origin = context.header("Origin");
        if (origin != null && !origin.equals(context.scheme() + "://" + context.host())) throw new ForbiddenResponse("Request not allowed");
        var site = context.header("Sec-Fetch-Site");
        if (site != null && !SAME_SITE.contains(site)) throw new ForbiddenResponse("Request not allowed");
        var type = Optional.ofNullable(context.contentType()).orElse("").split(";", 2)[0].strip();
        if (BODY_METHODS.contains(method) && !"application/json".equalsIgnoreCase(type)) throw new UnsupportedMediaTypeResponse("Send requests as application/json");
    }
}
