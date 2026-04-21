package br.com.doistech.apicondomanagersaas.dto.condominio;

public record CondominioNormalizationResponse(
        Long condominioId,
        boolean dryRun,
        int unidadesRelacionadas,
        int pessoasRelacionadas,
        int pessoasAtualizadas,
        int pessoasUnidadesRelacionadas,
        int pessoasUnidadesAtualizadas,
        int vinculosRelacionados,
        int vinculosAtualizados,
        int usuariosRelacionados,
        int usuariosAtualizados,
        int reservasRelacionadas,
        int reservasAtualizadas,
        int veiculosRelacionados,
        int veiculosAtualizados,
        int petsRelacionados,
        int petsAtualizados,
        int ocorrenciasRelacionadas,
        int ocorrenciasAtualizadas,
        int conversasRelacionadas,
        int conversasAtualizadas
) {
}
