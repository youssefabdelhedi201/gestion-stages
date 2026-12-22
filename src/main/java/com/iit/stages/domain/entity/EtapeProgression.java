package com.iit.stages.domain.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Avancement declare par l'etudiant, puis valide ou refuse par l'encadrant. */
@Entity
public class EtapeProgression {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stage_id")
    private Stage stage;

    @Column(nullable = false)
    private String titre;

    @Column(length = 2000)
    private String travaux;

    private int pourcentage;

    @Column(nullable = false)
    private LocalDate dateDeclaration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutEtape statut = StatutEtape.DECLAREE;

    private String commentaire;

    public EtapeProgression() {}
    public EtapeProgression(Stage stage, String titre, String travaux, int pourcentage) {
        this.stage = stage; this.titre = titre; this.travaux = travaux; this.pourcentage = pourcentage;
        this.dateDeclaration = LocalDate.now();
    }

    public void evaluer(StatutEtape statut, String commentaire) {
        this.statut = statut; this.commentaire = commentaire;
    }

    public Long getId() { return id; }
    public Stage getStage() { return stage; }
    public String getTitre() { return titre; }
    public String getTravaux() { return travaux; }
    public int getPourcentage() { return pourcentage; }
    public LocalDate getDateDeclaration() { return dateDeclaration; }
    public StatutEtape getStatut() { return statut; }
    public String getCommentaire() { return commentaire; }
}
