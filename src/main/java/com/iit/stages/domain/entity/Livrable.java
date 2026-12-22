package com.iit.stages.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Livrable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id")
    private Stage stage;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String lien;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private LocalDate dateDepot;

    public Livrable() {}
    public Livrable(Stage stage, String titre, String lien, String description) {
        this.stage = stage; this.titre = titre; this.lien = lien; this.description = description;
        this.dateDepot = LocalDate.now();
    }

    public Long getId() { return id; }
    public Stage getStage() { return stage; }
    public String getTitre() { return titre; }
    public String getLien() { return lien; }
    public String getDescription() { return description; }
    public LocalDate getDateDepot() { return dateDepot; }
}
