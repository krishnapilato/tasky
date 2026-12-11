package io.github.krishnapilato.tasky;

import org.h2.jdbcx.JdbcConnectionPool;

/** Thread-safe Singleton that owns the application's H2 connection pool. */
final class Database {

    private static final Database INSTANCE = new Database();

    private final JdbcConnectionPool dataSource;

    private Database() {
        dataSource = JdbcConnectionPool.create("jdbc:h2:mem:tasky;DB_CLOSE_DELAY=-1", "tasky", "");
    }

    static Database getInstance() {
        return INSTANCE;
    }

    JdbcConnectionPool dataSource() {
        return dataSource;
    }
}
