package hello.jdbc.repository;

import hello.jdbc.connection.DBConnectionUtil;
import hello.jdbc.domain.Member;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.support.JdbcUtils;

import javax.sql.DataSource;
import java.sql.*;
import java.util.NoSuchElementException;

/**
 * JDBC - DataSource 사용, JdbcUtils 사용
 */
@Slf4j
public class MemberRepositoryV1 {

    // 외부에서 DataSource를 주입 받아서 사용 - 이는 인터페이스이기 때문에 DriverManagerDataSource에서 HikariDataSource로 변경되어도 해당 코드 변경 x
    private final DataSource dataSource;

    public MemberRepositoryV1(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // 저장
    public Member save(Member member) throws SQLException {
        String sql = "insert into member(member_id, money) values(?, ?)"; // 이처럼 파라미터 바인딩 방식으로 해야 SQL Injection 예방

        Connection con = null;
        // 이걸로 데이터베이스 쿼리를 날림 - SQL Injection 공격을 예방하기 위해 PreparedStatement을 사용
        PreparedStatement pstmt = null;

        try {
            con = getConnection();
            pstmt = con.prepareStatement(sql);
            pstmt.setString(1, member.getMemberId()); // sql의 (?, ?) 의 값을 채워 넣음
            pstmt.setInt(2, member.getMoney()); // sql의 (?, ?) 의 값을 채워 넣음

            pstmt.executeUpdate(); // 위에서 Statement를 통해 준비된 SQL이 커넥션을 통해 실제 데이터베이스에 전달

            return member;
        } catch (SQLException e) {
            log.error("db error", e);
            throw e;
        } finally {
            close(con, pstmt, null); // 수동으로 사용한, pstmt, con을 닫아줘야함. (pstmt -> con 순으로 close)
        }
    }

    // 사용한 리소스를 모두 닫아야함
    private void close(Connection con, Statement stmt, ResultSet rs) {

        JdbcUtils.closeResultSet(rs); // JDBC를 편리하게 다루는 Sping이 제공하는 메서드
        JdbcUtils.closeStatement(stmt);
        JdbcUtils.closeConnection(con);
//        if (rs != null) {
//            try {
//                rs.close();
//            }
//            catch (SQLException e) {
//                log.info("error", e);
//            }
//        }
//
//        if (stmt != null) {
//            try {
//                stmt.close();
//            }
//            catch (SQLException e) {
//                log.info("error", e);
//            }
//        }
//
//        if (con != null) {
//            try {
//                con.close();
//            } catch (SQLException e) {
//                log.info("error", e);
//            }
//        }
    }

    // 조회
    public Member findById(String memberId) throws SQLException {
        String sql = "select * from member where member_id = ?";

        Connection con = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            con = getConnection();
            pstmt = con.prepareStatement(sql);
            pstmt.setString(1, memberId); // member_id = ?의 값 채우기

            rs = pstmt.executeQuery(); // 데이터를 조회할 때는, executeUpdate()가 아닌 executeQuery()를 사용함.

            if (rs.next()) {
                Member member = new Member();
                member.setMemberId(rs.getString("member_id"));
                member.setMoney(rs.getInt("money"));

                return member;
            } else {
                throw new NoSuchElementException("member not found memberId=" + memberId);
            }
        } catch (SQLException e) {
            log.error("db error", e);
            throw e;
        } finally {
            close(con, pstmt, rs);
        }
    }

    // 수정
    public void update(String memberId, int money) throws SQLException {

        String sql = "update member set money=? where member_id=?";
        Connection con = null;
        PreparedStatement pstmt = null;

        try {
            con = getConnection();
            pstmt = con.prepareStatement(sql);
            pstmt.setInt(1, money);
            pstmt.setString(2, memberId);

            int resultSize = pstmt.executeUpdate(); // 쿼리를 실행하고 영향을 받은 row의 수를 반환한다 - resultSize
            log.info("resultSize={}", resultSize);

        } catch (SQLException e) {
            log.error("db error", e);
            throw e;
        } finally {
            close(con, pstmt, null);
        }

    }

    // 삭제
    public void delete(String memberId) throws SQLException {

        String sql = "delete from member where member_id=?";
        Connection con = null;
        PreparedStatement pstmt = null;

        try {
            con = getConnection();
            pstmt = con.prepareStatement(sql);
            pstmt.setString(1, memberId);

            pstmt.executeUpdate();

        } catch (SQLException e) {
            log.error("db error", e);
            throw e;
        } finally {
            close(con, pstmt, null);
        }
    }

    private Connection getConnection() throws SQLException {
        Connection con = dataSource.getConnection();
        log.info("get connection={}, class={}", con, con.getClass());

        return con;
    }
}

