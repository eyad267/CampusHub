package com.campushub.config;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@Component
public class CairoSessionTimeZone implements BeanPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(CairoSessionTimeZone.class);
    private static final ZoneId CAMPUS_ZONE = ZoneId.of("Africa/Cairo");

    private final String offset = OffsetDateTime.now(CAMPUS_ZONE).getOffset().getId().replace("Z", "+00:00");
    private final String initSql = "SET time_zone = '" + offset + "'";

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof HikariDataSource dataSource) {
            dataSource.setConnectionInitSql(initSql);
            log.info("Database sessions use the Cairo offset {} (UTC{}).", offset, offset);
        }
        return bean;
    }
}
