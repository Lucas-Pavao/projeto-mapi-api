package com.projeto.mapi.service.relatorio;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Relatórios e datasets do MAPi servidos pela IA (onda 19; projeto-mapi-ai/mapi_ai/relatorios.py). Só leitura. O nome
 * pedido nunca vira caminho: a IA só serve o que está no catálogo dela.
 */
public interface RelatorioClient {

    /** Arquivo baixado da IA, com o tipo e o nome que ela informou. */
    record Arquivo(byte[] bytes, String contentType, String nomeArquivo) {}

    JsonNode listaRelatorios();

    JsonNode relatorio(String nome);

    Arquivo arquivoRelatorio(String nome, String arquivo);

    JsonNode listaDatasets();

    Arquivo dataset(String nome);
}
