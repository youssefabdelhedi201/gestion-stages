package com.iit.stages.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Observation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id")
    private Stage stage;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = 2000)
    private String contenu;

    @Column(length = 2000)
    private String recommandation;

    public Observation() {}
    public Observation(Stage stage, String contenu, String recommandation) {
        this.stage = stage; this.date = LocalDate.now(); this.contenu = contenu; this.recommandation = recommandation;
    }

    public Long getId() { return id; }
    public Stage getStage() { return stage; }
    public LocalDate getDate() { return date; }
    public String getContenu() { return contenu; }
    public String getRecommandation() { return recommandation; }
}
