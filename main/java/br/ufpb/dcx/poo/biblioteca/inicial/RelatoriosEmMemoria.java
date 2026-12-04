package br.ufpb.dcx.poo.biblioteca.inicial;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import br.ufpb.dcx.poo.biblioteca.contrato.ItemView;
import br.ufpb.dcx.poo.biblioteca.contrato.RelatorioService;
import br.ufpb.dcx.poo.biblioteca.contrato.StatusExemplar;
import br.ufpb.dcx.poo.biblioteca.contrato.UsuarioView;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.DadosInvalidosException;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.PersistenciaException;
import br.ufpb.dcx.poo.biblioteca.dominio.Emprestimo;
import br.ufpb.dcx.poo.biblioteca.dominio.Exemplar;
import br.ufpb.dcx.poo.biblioteca.dominio.Item;
import br.ufpb.dcx.poo.biblioteca.dominio.Usuario;

/**
 * Relatórios de leitura sobre o estado em memória.
 *
 * <p>Todos os relatórios só leem o contexto: nenhum altera item, exemplar, usuário ou
 * empréstimo. Cada um é um pipeline de Streams cujo resultado sai da operação
 * terminal, sem lambdas com efeito colateral.</p>
 */
public class RelatoriosEmMemoria implements RelatorioService {

    private final ContextoBiblioteca contexto;

    RelatoriosEmMemoria(ContextoBiblioteca contexto) {
        this.contexto = contexto;
    }

    /**
     * Os {@code n} itens com mais empréstimos (ativos e devolvidos), do maior para o
     * menor; empate pelo título sem distinguir caixa. Itens sem empréstimo não aparecem.
     * @throws DadosInvalidosException se {@code n} for menor ou igual a zero
     */
    @Override
    public List<ItemView> itensMaisEmprestados(int n) {
        if (n <= 0) {
            throw new DadosInvalidosException("A quantidade de itens deve ser positiva.");
        }
        return emprestimosPorItem().entrySet().stream()
                .sorted(MAIS_EMPRESTADO_PRIMEIRO)
                .limit(n)
                .map(Map.Entry::getKey)
                .map(Visoes::deItem)
                .toList();
    }

    /**
     * Quantidade de empréstimos (ativos e devolvidos) por categoria, em minúsculas.
     * Categorias sem empréstimo não aparecem; sem empréstimos, o mapa é vazio.
     */
    @Override
    public Map<String, Long> emprestimosPorCategoria() {
        return emprestimos().stream()
                .map(emprestimo -> emprestimo.getExemplar().getItem().getCategoria())
                .filter(RelatoriosEmMemoria::temTexto)
                .map(categoria -> categoria.toLowerCase(Locale.ROOT))
                .collect(groupingBy(Function.identity(), counting()));
    }

    /**
     * Usuários com algum empréstimo não devolvido cuja data prevista é anterior a
     * {@code data}. Cada usuário aparece uma vez, em ordem de matrícula.
     * @throws DadosInvalidosException se {@code data} for nula
     */
    @Override
    public List<UsuarioView> usuariosComAtraso(LocalDate data) {
        if (data == null) {
            throw new DadosInvalidosException("A data de consulta é obrigatória.");
        }
        return emprestimos().stream()
                .filter(Emprestimo::isAtivo)
                .filter(emprestimo -> emprestimo.getDataPrevistaDeDevolucao().isBefore(data))
                .map(Emprestimo::getUsuario)
                .distinct()
                .sorted(Comparator.comparing(Usuario::getMatricula))
                .map(Visoes::deUsuario)
                .toList();
    }

    /**
     * Exemplares emprestados divididos pelos exemplares em circulação (todos menos os
     * baixados). Sem exemplares em circulação, devolve 0.0.
     */
    @Override
    public double taxaDeOcupacaoDoAcervo() {
        long emCirculacao = contarExemplares(status -> status != StatusExemplar.INDISPONIVEL);
        if (emCirculacao == 0) {
            return 0.0;
        }
        long emprestados = contarExemplares(status -> status == StatusExemplar.EMPRESTADO);
        return (double) emprestados / emCirculacao;
    }

    /** Fora do escopo cobrado na Entrega 3; mantido por causa do contrato congelado. */
    @Override
    public int importarItensEmLote(Path arquivo) throws PersistenciaException {
        throw new UnsupportedOperationException("Entrega 3: importação em lote não implementada");
    }

    private static final Comparator<Map.Entry<Item, Long>> MAIS_EMPRESTADO_PRIMEIRO =
            Map.Entry.<Item, Long>comparingByValue().reversed()
                    .thenComparing(entrada -> entrada.getKey().getTitulo(),
                            String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(entrada -> entrada.getKey().getCodigo());

    private Map<Item, Long> emprestimosPorItem() {
        return emprestimos().stream()
                .map(emprestimo -> emprestimo.getExemplar().getItem())
                .collect(groupingBy(Function.identity(), counting()));
    }

    private long contarExemplares(Predicate<StatusExemplar> condicao) {
        return contexto.exemplares.values().stream()
                .map(Exemplar::getStatus)
                .filter(condicao)
                .count();
    }

    private Collection<Emprestimo> emprestimos() {
        return contexto.emprestimos.values();
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }
}
