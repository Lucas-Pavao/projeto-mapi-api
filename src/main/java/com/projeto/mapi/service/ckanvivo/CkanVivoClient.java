package com.projeto.mapi.service.ckanvivo;

/** Acesso HTTP a um recurso do CKAN do Recife: metadados (resource_show) e o arquivo. */
public interface CkanVivoClient {

    record Download(String resourceId, String name, String lastModified, byte[] bytes) {}

    /** Baixa o arquivo atual do recurso. Falha de rede ou HTTP lança SourceUnavailableException. */
    Download fetch(String resourceId);
}
