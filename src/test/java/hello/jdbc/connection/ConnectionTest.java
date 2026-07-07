package hello.jdbc.connection;

import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.sql.DataSource;

import static hello.jdbc.connection.ConnectionConst.*;

@Slf4j
public class ConnectionTest {

    // 1. 기존 DriverManager를 사용하여 매번 새로운 커넥션을 직접 획득하는 방식
    @Test
    void driverManager() throws SQLException {
        Connection con1 = DriverManager.getConnection(URL, USERNAME, PASSWORD); // 실시간으로 커넥션 하나를 얻는 것
        Connection con2 = DriverManager.getConnection(URL, USERNAME, PASSWORD);

        log.info("connection={}, class={}", con1, con1.getClass());
        log.info("connection={}, class={}", con2, con2.getClass());
    }

    // 2. 스프링이 제공하는 DataSource 구현체인 DriverManagerDataSource를 사용하는 방식 - 인터페이스를 통해 가져옴
    // 즉, Repository는 DataSource만 주입 받아서 의존하고, getConnection()만 호출하면 됨.
    @Test
    void dataSourceDriverManager() throws SQLException {
        // DriverManagerDataSource는 항상 새로운 커넥션을 획득합니다.
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, USERNAME, PASSWORD);
        useDataSource(dataSource);
    }

    // 3. 커넥션 풀을 사용하는 방식
    @Test
    void dataSourceConnectionPool() throws SQLException, InterruptedException {

        // 커넥션 풀링: HikariProxyConnection(Proxy) -> JdbcConnection(Target)
        // 커넥션 풀에서 커넥션을 생성하는 작업은 애플리케이션 실행 속도에 영향을 주지 않기 위해 별도의 쓰레드에서 작동함.
        HikariDataSource dataSource = new HikariDataSource(); // Hiakri를 사용 - Spring에서 JDBC를 쓰면 자동으로 import

        dataSource.setJdbcUrl(URL);
        dataSource.setUsername(USERNAME);
        dataSource.setPassword(PASSWORD);
        dataSource.setMaximumPoolSize(10);
        dataSource.setPoolName("MyPool");

        useDataSource(dataSource);

        Thread.sleep(1000); //커넥션 풀에서 커넥션 생성 시간 대기
    }

    private void useDataSource(DataSource dataSource) throws SQLException {
        Connection con1 = dataSource.getConnection(); // 커넥션을 생성할 때, 필요한 정보를 일일이 다 넘길 필요가 없음
        Connection con2 = dataSource.getConnection();

        log.info("connection={}, class={}", con1, con1.getClass());
        log.info("connection={}, class={}", con2, con2.getClass());
    }

}
