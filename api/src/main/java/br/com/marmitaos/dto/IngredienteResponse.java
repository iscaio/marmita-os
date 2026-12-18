package br.com.marmitaos.dto;

import br.com.marmitaos.domain.CategoriaIngrediente;
import br.com.marmitaos.domain.Ingrediente;

public record IngredienteResponse(
        Long id,
        String nome,
        CategoriaIngrediente categoria,
        Integer quantidade,
        String unidade
) {

    public static IngredienteResponse from(Ingrediente ingrediente) {
        return new IngredienteResponse(
                ingrediente.getId(),
                ingrediente.getNome(),
                ingrediente.getCategoria(),
                ingrediente.getQuantidade(),
                ingrediente.getUnidade()
        );
    }
}
