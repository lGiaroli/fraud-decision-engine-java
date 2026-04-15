package com.portfolio.frauddecisionengine.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionVelocityQueryRepository {

    private static final String COUNT_RECENT_TRANSACTIONS_UP_TO_LIMIT_SQL = """
            select count(*)
            from (
                select 1
                from transactions
                where user_id = :userId
                  and created_at >= :cutoff
                order by created_at desc
                limit :limit
            ) recent_transactions
            """;

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public TransactionVelocityQueryRepository(NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    public long countRecentTransactionsUpToLimit(String userId, LocalDateTime cutoff, int limit) {
        if (limit <= 0) {
            return 0L;
        }

        Long count = namedParameterJdbcTemplate.queryForObject(
                COUNT_RECENT_TRANSACTIONS_UP_TO_LIMIT_SQL,
                Map.of(
                        "userId", userId,
                        "cutoff", Timestamp.valueOf(cutoff),
                        "limit", limit
                ),
                Long.class
        );

        return count == null ? 0L : count;
    }
}
