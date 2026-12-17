package com.incidenthub.incidenthub.audit;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Segunda conexión, a la base interna (incidenthub_audit) con su propio usuario SQL.
 * defaultCandidate = false: no sustituye a la DataSource principal de la aplicación,
 * así JPA sigue usando solo incidenthub_app.
 */
@Configuration
public class AuditDataSourceConfig {

    public static final String QUALIFIER = "auditDataSource";

    @Bean(name = QUALIFIER, defaultCandidate = false)
    @Qualifier(QUALIFIER)
    public DataSource auditDataSource(
            @Value("${incidenthub.audit.datasource.url}") String url,
            @Value("${incidenthub.audit.datasource.username}") String username,
            @Value("${incidenthub.audit.datasource.password}") String password) {
        HikariDataSource ds = new HikariDataSource();
        ds.setPoolName("audit");
        ds.setJdbcUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setMaximumPoolSize(5);
        return ds;
    }
}
