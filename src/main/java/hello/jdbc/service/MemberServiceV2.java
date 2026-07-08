package hello.jdbc.service;

import hello.jdbc.domain.Member;
import hello.jdbc.repository.MemberRepositoryV2;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 트랜잭션 - 파라미터 연동 및 커넥션 풀 원상태 회수 반환 구현체
 */
@Slf4j
@RequiredArgsConstructor
public class MemberServiceV2 {

    private final DataSource dataSource;
    private final MemberRepositoryV2 memberRepository;

    public void accountTransfer(String fromId, String toId, int money) throws SQLException {

        Connection con = dataSource.getConnection();

        try {
            con.setAutoCommit(false); // 트랜잭션 시작 (수동 커밋 모드로 변경)

            // 핵심 비즈니스 연산 구동
            bizLogic(con, fromId, toId, money); // Service에서 생성한 커넥션을 넘겨줌

            con.commit(); // 비즈니스 정상 완수 시 최종 영구 커밋
        } catch (Exception e) {
            con.rollback(); // 비즈니스 오동작 및 에러 발생 시 변경 사항 일괄 취소(원복)
            throw new IllegalStateException(e);
        } finally {
            release(con);
        }
    }

    // formId에서 toId로 money만큼 송금
    private void bizLogic(Connection con, String fromId, String toId, int money) throws SQLException {
        Member fromMember = memberRepository.findById(con, fromId); // 커넥션이 있는 findBy 함수 사용
        Member toMember = memberRepository.findById(con, toId); // 커넥션이 있는 findBy 함수 사용

        memberRepository.update(con, fromId, fromMember.getMoney() - money); // 커넥션이 있는 update 함수 사용
        validation(toMember);

        memberRepository.update(con, toId, toMember.getMoney() + money); // 커넥션이 있는 update 함수 사용
    }

    private void validation(Member toMember) {
        if (toMember.getMemberId().equals("ex")) {
            throw new IllegalStateException("이체중 예외 발생");
        }
    }

    private void release(Connection con) {
        if (con != null) {
            try {
                // 커넥션 풀 환경을 위한 원 상태 복구 작업 후 close 반납 진행
                con.setAutoCommit(true); // 이후에 다른 사람이 해당 커넥션을 얻었을 때, default인 autoCommit 상태로 되어야 하기 때문에 작성
                con.close(); // 커넥션 종료
            } catch (Exception e) {
                log.info("error", e);
            }
        }
    }
}