package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

/** A model the user runs with their own API key. */
@Getter
@Setter
@Entity
@Table(name = "favorite_models")
public class FavoriteModel {

    @Id
    @GeneratedValue(generator = "tsid")
    @GenericGenerator(name = "tsid", type = com.recallr.common.util.TsidGenerator.class)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(nullable = false, length = 200)
    private String model;

    @Column(nullable = false, length = 200)
    private String label;

    /** What chats store. Keys in ai.properties have no colon, so the two never clash. */
    public String key() {
        return provider + ":" + model;
    }
}
