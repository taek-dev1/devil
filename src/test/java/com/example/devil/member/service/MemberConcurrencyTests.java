package com.example.devil.member.service;

import com.example.devil.member.entity.Member;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MemberConcurrencyTests {

    @Autowired
    private MemberService memberService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void concurrentFirstLogin() throws Exception {

        String googleSub = "concurrency-test-" + UUID.randomUUID();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        Callable<Member> loginTask = () -> {
            readyLatch.countDown();
            startLatch.await();

            return memberService.registerOrUpdateGoogleMember(
                    googleSub,
                    "test@example.com",
                    "Concurrency Test",
                    null
            );
        };

        try {
            Future<Member> first = executor.submit(loginTask);
            Future<Member> second = executor.submit(loginTask);

            assertTrue(readyLatch.await(10, TimeUnit.SECONDS));
            startLatch.countDown();

            Member firstMember = first.get(20, TimeUnit.SECONDS);
            Member secondMember = second.get(20, TimeUnit.SECONDS);

            assertNotNull(firstMember.getId());
            assertEquals(firstMember.getId(), secondMember.getId());

            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM member WHERE google_sub = ?",
                    Long.class,
                    googleSub
            );

            assertEquals(1L, count.longValue());

        } finally {
            startLatch.countDown();
            executor.shutdownNow();

            if (executor.awaitTermination(20, TimeUnit.SECONDS)) {
                jdbcTemplate.update(
                        "DELETE FROM member WHERE google_sub = ?",
                        googleSub
                );
            }
        }
    }
}