package com.achal.jobportal.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

// Turns on @Cacheable and @CacheEvict. The cache itself is Redis (see application.properties).
@Configuration
@EnableCaching
public class CacheConfig {
}
