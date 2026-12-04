package br.ufpb.dcx.poo.biblioteca.inicial;

import br.ufpb.dcx.poo.biblioteca.contrato.ItemView;
import br.ufpb.dcx.poo.biblioteca.contrato.UsuarioView;
import br.ufpb.dcx.poo.biblioteca.dominio.Item;
import br.ufpb.dcx.poo.biblioteca.dominio.Usuario;

/**
 * Converte entidades do domínio nas visões do contrato.
 *
 * <p>Antes, a mesma conversão estava copiada em cada serviço. Centralizá-la aqui
 * garante que cadastro, consultas e relatórios devolvam a mesma visão do estado.</p>
 */
final class Visoes {

    private Visoes() {
    }

    static ItemView deItem(Item item) {
        return new ItemView(item.getCodigo(), item.getTitulo(), item.getAutoria(),
                item.getCategoria(), item.getAno(), item.totalDeExemplares(),
                item.exemplaresDisponiveis());
    }

    static UsuarioView deUsuario(Usuario usuario) {
        return new UsuarioView(usuario.getMatricula(), usuario.getNome(),
                usuario.isAtivo(), usuario.getEmprestimosAtivos());
    }
}
