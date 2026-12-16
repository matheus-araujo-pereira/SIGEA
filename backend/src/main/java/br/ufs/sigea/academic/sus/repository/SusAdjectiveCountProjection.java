package br.ufs.sigea.academic.sus.repository;

/**
 * Projeção agregada para contagem de avaliações SUS agrupadas por classificação adjetiva.
 */
public interface SusAdjectiveCountProjection {

    /**
     * Classificação adjetiva da Escala SUS (ex.: Melhor Imaginável, Bom, Regular, Pobre).
     *
     * @return Classificação adjetiva
     */
    String getAdjectiveRating();

    /**
     * Total de avaliações classificadas na respectiva faixa adjetiva.
     *
     * @return Quantidade de ocorrências
     */
    long getCount();
}
