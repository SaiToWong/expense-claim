package com.ac002.expense.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpaResourceResolverTest {

    @TempDir
    Path uiDir;

    @Test
    void fallbackKeepsApiAndAssetsOffTheSpaPage() {
        assertEquals("index.html", SpaResourceResolver.fallbackPath(""));
        assertEquals("index.html", SpaResourceResolver.fallbackPath("/"));
        assertEquals("index.html", SpaResourceResolver.fallbackPath("/applicant"));
        assertNull(SpaResourceResolver.fallbackPath("/api/auth/login"));
        assertNull(SpaResourceResolver.fallbackPath("api"));
        assertNull(SpaResourceResolver.fallbackPath("/actuator/health"));
        assertNull(SpaResourceResolver.fallbackPath("assets/index-abc123.js"));
        assertNull(SpaResourceResolver.fallbackPath("/favicon.ico"));
    }

    @Test
    void resolverServesIndexAndRealFiles() throws Exception {
        Files.writeString(uiDir.resolve("index.html"), "home");
        Files.createDirectories(uiDir.resolve("assets"));
        Files.writeString(uiDir.resolve("assets").resolve("app.js"), "js");

        Resource root = new DefaultResourceLoader().getResource(StaticResourceConfig.toFileUrl(uiDir.toString()));
        PathResourceResolver files = new PathResourceResolver();
        ResourceResolverChain chain = new ResourceResolverChain() {
            @Override
            public Resource resolveResource(jakarta.servlet.http.HttpServletRequest request, String requestPath,
                                             List<? extends Resource> locations) {
                return files.resolveResource(request, requestPath, locations, this);
            }

            @Override
            public String resolveUrlPath(String resourcePath, List<? extends Resource> locations) {
                return files.resolveUrlPath(resourcePath, locations, this);
            }
        };
        SpaResourceResolver resolver = new SpaResourceResolver();
        List<Resource> locations = List.of(root);

        Resource home = resolver.resolveResource(null, "", locations, chain);
        Resource asset = resolver.resolveResource(null, "assets/app.js", locations, chain);
        Resource spa = resolver.resolveResource(null, "applicant", locations, chain);
        Resource api = resolver.resolveResource(null, "api/auth/login", locations, chain);

        assertEquals("home", home.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals("js", asset.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals("home", spa.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        assertNull(api);
    }

    @Test
    void windowsStaticDirBecomesAFileUrl() throws Exception {
        assertEquals(
                "file:/C:/Users/aws/Downloads/expense-claim/frontend/dist/",
                StaticResourceConfig.toFileUrl("C:\\Users\\aws\\Downloads\\expense-claim\\frontend\\dist"));
        assertEquals(
                List.of("file:/C:/Users/aws/Downloads/expense-claim/frontend/dist/", "classpath:/static/"),
                StaticResourceConfig.locations("C:\\Users\\aws\\Downloads\\expense-claim\\frontend\\dist"));
        assertEquals(List.of("classpath:/static/"), StaticResourceConfig.locations("  "));

        Files.writeString(uiDir.resolve("index.html"), "from-disk");
        String url = StaticResourceConfig.toFileUrl(uiDir.toString()) + "index.html";
        Resource resource = new DefaultResourceLoader().getResource(url);
        assertTrue(resource.exists());
        assertEquals("from-disk", resource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }
}
