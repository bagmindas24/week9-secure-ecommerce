package com.ecommerce.security.config;

import com.ecommerce.security.multitenancy.TenantAwareRoutingDataSource;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class MultiTenantDataSourceConfig {

    @Bean
    public DataSource dataSource() {

        // Tenant 1 DB
        DataSource tenant1 = DataSourceBuilder.create()
                .url("jdbc:postgresql://localhost:5432/tenant1_db")
                .username("postgres")
                .password("password")
                .driverClassName("org.postgresql.Driver")
                .build();

        // Shared DB (fallback)
        DataSource shared = DataSourceBuilder.create()
                .url("jdbc:postgresql://localhost:5432/shared_db")
                .username("postgres")
                .password("password")
                .driverClassName("org.postgresql.Driver")
                .build();

        Map<Object, Object> targets = new HashMap<>();
        targets.put("tenant1", tenant1);

        TenantAwareRoutingDataSource routing = new TenantAwareRoutingDataSource();
        routing.setTargetDataSources(targets);
        routing.setDefaultTargetDataSource(shared);

        return routing;
    }
}