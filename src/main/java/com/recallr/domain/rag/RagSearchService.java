package com.recallr.domain.rag;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class RagSearchService {

    private static final RowMapper<RagSearchResult> ROW_MAPPER = (rs, rowNum) -> new RagSearchResult(
            rs.getLong("content_id"),
            rs.getString("title"),
            rs.getString("url"),
            rs.getInt("chunk_index"),
            rs.getString("text"),
            rs.getDouble("distance")
    );

    private final JdbcTemplate jdbcTemplate;

    public RagSearchService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RagSearchResult> search(Long userId, float[] queryEmbedding, int topK) {
        String vectorString = Arrays.toString(queryEmbedding);

        String sql = """
                SELECT cc.content_id,
                       c.title,
                       c.url,
                       cc.chunk_index,
                       cc.text,
                       cc.embedding <=> CAST(? AS vector) AS distance
                FROM content_chunks cc
                JOIN contents c ON c.id = cc.content_id
                WHERE cc.user_id = ?
                ORDER BY cc.embedding <=> CAST(? AS vector)
                LIMIT ?
                """;

        return jdbcTemplate.query(
                sql,
                ROW_MAPPER,
                vectorString,
                userId,
                vectorString,
                topK
        );
    }

    public List<RagSearchResult> searchItems(Long userId, List<Long> contentIds, float[] queryEmbedding, int topK) {
        // "+ 0" keeps Postgres off the HNSW index: it filters after picking neighbours
        // across all users, so the chosen items' chunks could be missed. An exact scan is cheap here.
        String sql = """
                SELECT cc.content_id,
                       c.title,
                       c.url,
                       cc.chunk_index,
                       cc.text,
                       cc.embedding <=> CAST(? AS vector) AS distance
                FROM content_chunks cc
                JOIN contents c ON c.id = cc.content_id
                WHERE cc.user_id = ? AND cc.content_id = ANY(?)
                ORDER BY (cc.embedding <=> CAST(? AS vector)) + 0
                LIMIT ?
                """;
        String vectorString = Arrays.toString(queryEmbedding);

        return jdbcTemplate.query(sql, ROW_MAPPER, vectorString, userId,
                contentIds.toArray(Long[]::new), vectorString, topK);
    }
}