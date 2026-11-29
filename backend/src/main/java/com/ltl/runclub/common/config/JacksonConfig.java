package com.ltl.runclub.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 日期格式配置：
 * 通过注册自定义 MappingJackson2HttpMessageConverter（优先于默认），
 * 统一 LocalDateTime/LocalDate 的 "yyyy-MM-dd HH:mm:ss" 空格分隔格式。
 */
@Configuration
public class JacksonConfig {

    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    private ObjectMapper buildMapper() {
        ObjectMapper om = new ObjectMapper();
        om.findAndRegisterModules();
        SimpleModule module = new SimpleModule();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);
        DateTimeFormatter df = DateTimeFormatter.ofPattern(DATE_PATTERN);
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dtf));
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(dtf));
        module.addSerializer(LocalDate.class, new LocalDateSerializer(df));
        module.addDeserializer(LocalDate.class, new LocalDateDeserializer(df));
        om.registerModule(module);
        return om;
    }

    /** 高优先级消息转换器，覆盖 Spring Boot 默认的 Jackson 转换器 */
    @Bean
    public MappingJackson2HttpMessageConverter mappingJackson2HttpMessageConverter() {
        MappingJackson2HttpMessageConverter converter =
                new MappingJackson2HttpMessageConverter(buildMapper());
        return converter;
    }
}
