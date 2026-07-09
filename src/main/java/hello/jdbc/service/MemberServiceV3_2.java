package hello.jdbc.service;

import hello.jdbc.domain.Member;
import hello.jdbc.repository.MemberRepositoryV3;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.sql.SQLException;

/**
 * 트랜잭션 - 트랜잭션 템플릿 적용 서비스 계층
 */
@Slf4j
public class MemberServiceV3_2 {

    private final TransactionTemplate txTemplate; // 반복되는 코드를 줄이기 위해 Template를 사용
    private final MemberRepositoryV3 memberRepository;

    public MemberServiceV3_2(PlatformTransactionManager transactionManager, MemberRepositoryV3 memberRepository) {

        // 생성자 의존 주입 시, 주입받은 트랜잭션 매니저를 감싸 템플릿을 완성시킨다.
        this.txTemplate = new TransactionTemplate(transactionManager);
        this.memberRepository = memberRepository;
    }

    public void accountTransfer(String fromId, String toId, int money) throws SQLException {

        // executeWithoutResult 람다 블록 안에서 모든 트랜잭션 생명주기가 은닉되어 대행 수행된다.
        txTemplate.executeWithoutResult((status) -> {
            try {
                // 핵심 비즈니스 로직만 호출
                bizLogic(fromId, toId, money);
            } catch (SQLException e) {
                // SQLException(체크 예외)은 람다 범위 밖으로 직접 던질 수 없으므로, 언체크 예외로 전환해 호출
                throw new IllegalStateException(e);
            }
        });
    }

    private void bizLogic(String fromId, String toId, int money) throws SQLException {
        Member fromMember = memberRepository.findById(fromId);
        Member toMember = memberRepository.findById(toId);

        memberRepository.update(fromId, fromMember.getMoney() - money);
        validation(toMember);
        memberRepository.update(toId, toMember.getMoney() + money);
    }

    private void validation(Member toMember) {
        if (toMember.getMemberId().equals("ex")) {
            throw new IllegalStateException("이체중 예외 발생");
        }
    }
}