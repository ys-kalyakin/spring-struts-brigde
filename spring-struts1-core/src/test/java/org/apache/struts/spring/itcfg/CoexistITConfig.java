package org.apache.struts.spring.itcfg;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import org.apache.struts.spring.StrutsEngineConfiguration;
import org.apache.struts.spring.itcoexist.PingController;

/**
 * Coexistence configuration: the engine shares one
 * <code>DispatcherServlet</code> with Spring MVC REST endpoints and a
 * catch-all <code>/**</code> resource handler. The resource handler mirrors
 * the mapping that used to consume <code>*.do</code> requests before the
 * engine's handler mapping was given the highest precedence.
 */
@Configuration
@EnableWebMvc
@Import(StrutsEngineConfiguration.class)
@ComponentScan(basePackageClasses = PingController.class)
public class CoexistITConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
            .addResourceLocations("classpath:/static/");
    }
}
