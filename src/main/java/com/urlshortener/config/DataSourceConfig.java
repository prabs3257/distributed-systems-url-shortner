package com.urlshortener.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Sets up two {@link DataSource}s – one for the primary (write) database and
 * one for the replica (read‑only).
 * A {@link RoutingDataSource} decides at runtime which datasource to use based
 * on the current transaction's
 * read‑only flag. All Spring Data JPA repositories will automatically use this
 * routing datasource.
 */
@Configuration
@EnableTransactionManagement
public class DataSourceConfig {

    /** Primary (write) datasource */
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.primary")
    public DataSourceProperties primaryDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = "primaryDataSource")
    public DataSource primaryDataSource(@Qualifier("primaryDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    /** Replica (read‑only) datasource */
    @Bean
    @ConfigurationProperties("spring.datasource.replica")
    public DataSourceProperties replicaDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean(name = "replicaDataSource")
    public DataSource replicaDataSource(@Qualifier("replicaDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    /**
     * Routing datasource that delegates to primary or replica based on transaction
     * read‑only flag
     */
    @Bean
    @Primary
    public DataSource dataSource(@Qualifier("primaryDataSource") DataSource primary,
            @Qualifier("replicaDataSource") DataSource replica) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        targetDataSources.put(DbType.PRIMARY, primary);
        targetDataSources.put(DbType.REPLICA, replica);

        RoutingDataSource routingDataSource = new RoutingDataSource();
        routingDataSource.setDefaultTargetDataSource(primary);
        routingDataSource.setTargetDataSources(targetDataSources);
        routingDataSource.afterPropertiesSet(); // Initialize the routing datasource

        return new org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy(routingDataSource);
    }

    /** Simple enum used as lookup keys for the routing datasource */
    public enum DbType {
        PRIMARY,
        REPLICA
    }

    /**
     * Extends {@link AbstractRoutingDataSource} and chooses the datasource based on
     * the current transaction.
     * If the transaction is marked as read‑only, the replica is used; otherwise the
     * primary is used.
     */
    public static class RoutingDataSource extends AbstractRoutingDataSource {
        @Override
        protected Object determineCurrentLookupKey() {
            return TransactionSynchronizationManager.isCurrentTransactionReadOnly()
                    ? DbType.REPLICA
                    : DbType.PRIMARY;
        }
    }
}
