package com.ecommerce.project.config;

import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class CloudinaryConfig implements WebMvcConfigurer {
    @Value("${cloudinary.cloudname}")
    private String cloudName;

    @Value("${cloudinary.apikey}")
    private String cloudAPIKEY;

    @Value("${cloudinary.apisecret}")
    private String cloudAPISECRET;
    @Bean
    public Cloudinary getCloudinary() {
        Map config = new HashMap();
        config.put("cloud_name", cloudName);
        config.put("api_key", cloudAPIKEY);
        config.put("api_secret", cloudAPISECRET);
        config.put("secure", true);
        return new Cloudinary(config);
    }
}
