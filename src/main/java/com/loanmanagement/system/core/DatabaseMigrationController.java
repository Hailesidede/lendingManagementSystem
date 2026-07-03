package com.loanmanagement.system.core;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.integration.spring.SpringResourceAccessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;

@RestController
@RequestMapping("/api/database")
public class DatabaseMigrationController {

    private final DataSource dataSource;
    private final ResourceLoader resourceLoader;

    private final String liquibaseContexts;

    public DatabaseMigrationController(DataSource dataSource, ResourceLoader resourceLoader,
                                       @Value("${spring.liquibase.contexts:prod}") String liquibaseContexts) {
        this.dataSource = dataSource;
        this.resourceLoader = resourceLoader;
        this.liquibaseContexts = liquibaseContexts;
    }

    @PostMapping("/migrate")
    public ResponseEntity<String> triggerMigrations() {
        try (Connection connection = dataSource.getConnection()) {

            // 1. Initialize the Liquibase database connection wrapper
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));

            // 2. Point Liquibase to your master changelog
            Liquibase liquibase = new Liquibase(
                    "db/changelog/db.changelog-master.xml",
                    new SpringResourceAccessor(resourceLoader),
                    database
            );

            // 3. Execute the migration.
            // We pass "dev,test" contexts here so v002-seed-data.xml runs.
            Contexts contextsToRun = new Contexts(liquibaseContexts);

            liquibase.update(contextsToRun, new LabelExpression());

            return ResponseEntity.ok("Liquibase migrations executed successfully!");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Migration failed: " + e.getMessage());
        }
    }
}
