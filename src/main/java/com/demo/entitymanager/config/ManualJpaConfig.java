package com.demo.entitymanager.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class ManualJpaConfig {

    @Bean(name = "manualEntityManagerFactory", destroyMethod = "close")
    public EntityManagerFactory manualEntityManagerFactory(DataSource dataSource) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.nonJtaDataSource", dataSource);

        return Persistence.createEntityManagerFactory("demo-native-pu", properties);
    }

    @Bean(name = "manualSharedEntityManager", destroyMethod = "close")
    public EntityManager manualSharedEntityManager(
            @Qualifier("manualEntityManagerFactory") EntityManagerFactory emf) {
        // incorrecto a propósito, para reproducir el bug
        return emf.createEntityManager();
    }
}