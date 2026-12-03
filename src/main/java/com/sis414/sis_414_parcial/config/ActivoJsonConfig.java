package com.sis414.sis_414_parcial.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.sis414.sis_414_parcial.dto.AltaActivoRequest;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.util.List;

@Configuration
public class ActivoJsonConfig implements WebMvcConfigurer {
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (var converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter json) {
                var estricto = json.getObjectMapper().copy()
                        .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                        .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
                json.registerObjectMappersForType(AltaActivoRequest.class,
                        tipos -> tipos.put(MediaType.APPLICATION_JSON, estricto));
            }
        }
    }
}
