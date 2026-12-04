package com.ac002.expense.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.ResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

import java.util.List;

/**
 * Serves the built React app from the same process as the API.
 * Extension-less paths fall back to index.html. /api and /actuator do not.
 */
class SpaResourceResolver implements ResourceResolver {

    @Override
    public Resource resolveResource(HttpServletRequest request, String requestPath,
                                    List<? extends Resource> locations, ResourceResolverChain chain) {
        if (isRoot(requestPath)) {
            return chain.resolveResource(request, "index.html", locations);
        }
        Resource resolved = chain.resolveResource(request, requestPath, locations);
        if (resolved != null) {
            return resolved;
        }
        String fallback = fallbackPath(requestPath);
        if (fallback == null) {
            return null;
        }
        return chain.resolveResource(request, fallback, locations);
    }

    @Override
    public String resolveUrlPath(String resourcePath, List<? extends Resource> locations, ResourceResolverChain chain) {
        return chain.resolveUrlPath(resourcePath, locations);
    }

    static String fallbackPath(String requestPath) {
        String path = stripQuery(requestPath);
        if (path.isEmpty()) {
            return "index.html";
        }
        if (isReserved(path)) {
            return null;
        }
        int slash = path.lastIndexOf('/');
        String last = slash >= 0 ? path.substring(slash + 1) : path;
        if (last.contains(".")) {
            return null;
        }
        return "index.html";
    }

    private static boolean isRoot(String requestPath) {
        String path = stripQuery(requestPath);
        return path.isEmpty();
    }

    private static String stripQuery(String requestPath) {
        String path = requestPath == null ? "" : requestPath;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        return path;
    }

    private static boolean isReserved(String path) {
        return path.equals("api") || path.startsWith("api/")
                || path.equals("actuator") || path.startsWith("actuator/");
    }
}
