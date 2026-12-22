package com.iit.stages.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Reunion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id")
    private Stage stage;

    @Column(nullable = false)
    private LocalDateTime dateHeure;

    private String lieu;

    @Column(nullable = false)
    private String ordreDuJour;

    @Column(length = 2000)
    private String compteRendu;

    public Reunion() {}
    public Reunion(Stage stage, LocalDateTime dateHeure, String lieu, String ordreDuJour) {
        this.stage = stage; this.dateHeure = dateHeure; this.lieu = lieu; this.ordreDuJour = ordreDuJour;
    }

    public Long getId() { return id; }
    public Stage getStage() { return stage; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }
    public String getOrdreDuJour() { return ordreDuJour; }
    public void setOrdreDuJour(String ordreDuJour) { this.ordreDuJour = ordreDuJour; }
    public String getCompteRendu() { return compteRendu; }
    public void setCompteRendu(String compteRendu) { this.compteRendu = compteRendu; }
}
