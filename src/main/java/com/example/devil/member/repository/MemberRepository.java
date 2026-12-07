package com.example.devil.member.repository;

import com.example.devil.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByGoogleSub(String googleSub);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO member (
                google_sub,
                email,
                name,
                profile_image_url,
                created_at,
                updated_at,
                last_login_at
            )
            VALUES (
                :googleSub,
                :email,
                :name,
                :profileImageUrl,
                :loggedInAt,
                :loggedInAt,
                :loggedInAt
            )
            ON CONFLICT (google_sub)
            DO UPDATE SET
                email = EXCLUDED.email,
                name = EXCLUDED.name,
                profile_image_url = EXCLUDED.profile_image_url,
                updated_at = GREATEST(member.updated_at, EXCLUDED.updated_at),
                last_login_at = GREATEST(member.last_login_at, EXCLUDED.last_login_at)
            """, nativeQuery = true)
    void upsertGoogleMember(
            @Param("googleSub") String googleSub,
            @Param("email") String email,
            @Param("name") String name,
            @Param("profileImageUrl") String profileImageUrl,
            @Param("loggedInAt") Instant loggedInAt
    );
}