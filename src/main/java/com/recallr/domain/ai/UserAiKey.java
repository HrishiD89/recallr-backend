package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

/** A user's own API key for one provider. */
@Getter
@Setter
@Entity
@Table(name = "user_ai_keys")
public class UserAiKey {

    @Id
    @GeneratedValue(generator = "tsid")
    @GenericGenerator(name = "tsid", type = com.recallr.common.util.TsidGenerator.class)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(name = "encrypted_key", nullable = false, columnDefinition = "TEXT")
    private String encryptedKey;

    // Last 4 characters, so the user can tell their keys apart.
    @Column(nullable = false, length = 4)
    private String hint;
}
