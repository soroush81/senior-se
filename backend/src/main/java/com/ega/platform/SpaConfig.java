package com.ega.platform;

import java.io.IOException;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the built SPA from classpath:/static. Existing files (e.g. /assets/index-abc.js) are served as is;
 * client-side routes (no file extension, e.g. /lessons/x) get index.html; /api and /actuator never fall back,
 * so unknown API paths stay 404. Controllers are matched before this handler.
 */
@Configuration
class SpaConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new SpaFallbackResolver());
    }

    static final class SpaFallbackResolver extends PathResourceResolver {
        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource requested = location.createRelative(resourcePath);
            if (requested.exists() && requested.isReadable()) {
                return requested;
            }
            boolean backendPath = resourcePath.startsWith("api/") || resourcePath.startsWith("actuator/");
            String lastSegment = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
            if (backendPath || lastSegment.contains(".")) {
                return null; // 404
            }
            Resource index = new ClassPathResource("static/index.html");
            return index.exists() ? index : null;
        }
    }
}
