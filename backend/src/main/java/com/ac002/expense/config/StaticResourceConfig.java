package com.ac002.expense.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(StaticResourceConfig.class);

    private final String staticDir;

    public StaticResourceConfig(@Value("${app.static.dir:}") String staticDir) {
        this.staticDir = staticDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        List<String> locations = locations(staticDir);
        log.info("Serving the expense-claim UI from {}", locations);
        registry.addResourceHandler("/**")
                .addResourceLocations(locations.toArray(String[]::new))
                .resourceChain(false)
                .addResolver(new SpaResourceResolver());
    }

    static List<String> locations(String staticDir) {
        List<String> locations = new ArrayList<>();
        if (staticDir != null && !staticDir.isBlank()) {
            locations.add(toFileUrl(staticDir));
        }
        locations.add("classpath:/static/");
        return List.copyOf(locations);
    }

    static String toFileUrl(String dir) {
        String normalized = dir.trim().replace('\\', '/');
        if (normalized.startsWith("file:")) {
            return normalized.endsWith("/") ? normalized : normalized + "/";
        }
        if (!normalized.endsWith("/")) {
            normalized = normalized + "/";
        }
        if (normalized.length() >= 2 && normalized.charAt(1) == ':') {
            return "file:/" + normalized;
        }
        return "file:" + normalized;
    }
}
