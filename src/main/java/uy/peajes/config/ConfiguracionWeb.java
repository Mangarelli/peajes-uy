package uy.peajes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import uy.peajes.controlador.InterceptorSesion;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorSesion interceptorSesion;

    public ConfiguracionWeb(InterceptorSesion interceptorSesion) {
        this.interceptorSesion = interceptorSesion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(interceptorSesion).addPathPatterns("/api/propietario/**", "/api/admin/**");
    }
}
