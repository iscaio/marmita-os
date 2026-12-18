package br.com.marmitaos.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "perfis_dieta",
        indexes = @Index(name = "idx_perfis_dieta_usuario_id", columnList = "usuario_id"),
        uniqueConstraints = @UniqueConstraint(name = "uk_perfis_dieta_usuario", columnNames = "usuario_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerfilDieta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ObjetivoDieta objetivo;

    @Column(name = "calorias_diarias", nullable = false)
    private Integer caloriasDiarias;

    @Column(name = "proteinas_diarias", nullable = false)
    private Integer proteinasDiarias;

    @Column(name = "refeicoes_por_dia", nullable = false)
    private Integer refeicoesPorDia;

    @Column(length = 1000)
    private String observacoes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;
}
