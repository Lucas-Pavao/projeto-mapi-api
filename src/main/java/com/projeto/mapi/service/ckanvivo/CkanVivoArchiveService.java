package com.projeto.mapi.service.ckanvivo;

/** Guarda o conteúdo dos feeds "Dados Vivos" do CKAN do Recife quando ele muda (V54). */
public interface CkanVivoArchiveService {

    /** Resultado de uma rodada: conteúdos novos, repetidos e falhas. */
    record Result(int novos, int repetidos, int falhas) {}

    Result collect();
}
