package br.ufpb.dcx.poo.biblioteca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import br.ufpb.dcx.poo.biblioteca.contrato.Biblioteca;
import br.ufpb.dcx.poo.biblioteca.contrato.EmprestimoService;
import br.ufpb.dcx.poo.biblioteca.contrato.ItemView;
import br.ufpb.dcx.poo.biblioteca.contrato.RelatorioService;
import br.ufpb.dcx.poo.biblioteca.contrato.UsuarioView;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.DadosInvalidosException;

/**
 * Testes dos relatórios da Entrega 3, sempre pela {@link Fabrica}.
 *
 * <p>Acervo comum: "Dom Casmurro" (Livro, T1 e T2), "auto da compadecida" (livro, T3),
 * "Batman" (Quadrinhos, T4) e "Revista Sem Uso" (Revista, T5). Usuários cadastrados
 * fora da ordem de matrícula: M3 Ana, M1 Bia, M2 Caio. Todas as datas são fixas.</p>
 */
class RelatoriosTest {
    private static final LocalDate DIA = LocalDate.of(2026, 10, 1);
    private static final LocalDate PREVISTO = DIA.plusDays(EmprestimoService.PRAZO_EM_DIAS);

    private Biblioteca biblioteca;
    private RelatorioService relatorios;

    @BeforeEach
    void preparar() throws Exception {
        biblioteca = Fabrica.novaBiblioteca();
        relatorios = biblioteca.relatorios();

        biblioteca.acervo().cadastrarItem("L1", "Dom Casmurro", "Machado", "Livro", 1899);
        biblioteca.acervo().cadastrarItem("L2", "auto da compadecida", "Suassuna", "livro", 1955);
        biblioteca.acervo().cadastrarItem("H1", "Batman", "DC", "Quadrinhos", 1986);
        biblioteca.acervo().cadastrarItem("R1", "Revista Sem Uso", "Editora", "Revista", 2020);
        biblioteca.acervo().adicionarExemplar("L1", "T1");
        biblioteca.acervo().adicionarExemplar("L1", "T2");
        biblioteca.acervo().adicionarExemplar("L2", "T3");
        biblioteca.acervo().adicionarExemplar("H1", "T4");
        biblioteca.acervo().adicionarExemplar("R1", "T5");

        biblioteca.usuarios().cadastrarUsuario("M3", "Ana");
        biblioteca.usuarios().cadastrarUsuario("M1", "Bia");
        biblioteca.usuarios().cadastrarUsuario("M2", "Caio");
    }

    // ---------------------------------------------------------------- emprestimosPorCategoria

    @Test
    @DisplayName("por categoria: sem empréstimos, o mapa é vazio")
    void porCategoriaSemEmprestimos() {
        assertEquals(Map.of(), relatorios.emprestimosPorCategoria());
    }

    @Test
    @DisplayName("por categoria: caixas diferentes somam juntas e devolvidos contam")
    void porCategoriaAgrupaSemCaixa() throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        biblioteca.emprestimos().devolver("T1", DIA.plusDays(2));
        biblioteca.emprestimos().emprestar("T1", "M2", DIA.plusDays(3));
        biblioteca.emprestimos().emprestar("T3", "M3", DIA);
        biblioteca.emprestimos().emprestar("T4", "M1", DIA);

        assertEquals(Map.of("livro", 3L, "quadrinhos", 1L),
                relatorios.emprestimosPorCategoria());
    }

    @Test
    @DisplayName("por categoria: item sem categoria não gera chave nula")
    void porCategoriaIgnoraItemSemCategoria() throws Exception {
        biblioteca.acervo().cadastrarItem("X1", "Sem Categoria", "Autor", null, 2000);
        biblioteca.acervo().adicionarExemplar("X1", "T9");
        biblioteca.emprestimos().emprestar("T9", "M1", DIA);
        biblioteca.emprestimos().emprestar("T4", "M1", DIA);

        assertEquals(Map.of("quadrinhos", 1L), relatorios.emprestimosPorCategoria());
    }

    // ---------------------------------------------------------------- taxaDeOcupacaoDoAcervo

    @Test
    @DisplayName("ocupação: acervo sem exemplares devolve 0.0")
    void ocupacaoSemExemplares() {
        assertEquals(0.0, Fabrica.novaBiblioteca().relatorios().taxaDeOcupacaoDoAcervo());
    }

    /*
     * Caso-limite novo (fronteira: denominador zero com exemplares cadastrados).
     * Há exemplares, mas todos baixados; nenhum está em circulação. Uma implementação
     * que dividisse pelo total cadastrado devolveria 0.0 por acaso, mas uma que
     * dividisse pelos em circulação sem guarda devolveria NaN.
     */
    @Test
    @DisplayName("ocupação: todos os exemplares baixados devolve 0.0, não NaN")
    void ocupacaoComTodosBaixados() throws Exception {
        for (String tombo : List.of("T1", "T2", "T3", "T4", "T5")) {
            biblioteca.acervo().baixarExemplar(tombo);
        }
        assertEquals(0.0, relatorios.taxaDeOcupacaoDoAcervo());
    }

    @ParameterizedTest(name = "{0} de 4 exemplares em circulação emprestados → taxa {1}")
    @CsvSource({
            "0, 0.0",
            "1, 0.25",
            "2, 0.5",
            "4, 1.0"
    })
    @DisplayName("ocupação: emprestados divididos pelos exemplares em circulação")
    void ocupacaoProporcional(int emprestados, double esperada) throws Exception {
        biblioteca.acervo().baixarExemplar("T5");
        List<String> tombos = List.of("T1", "T2", "T3", "T4");
        List<String> matriculas = List.of("M1", "M2", "M3", "M1");
        for (int i = 0; i < emprestados; i++) {
            biblioteca.emprestimos().emprestar(tombos.get(i), matriculas.get(i), DIA);
        }
        assertEquals(esperada, relatorios.taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    @Test
    @DisplayName("ocupação: exemplar reservado está em circulação, mas não emprestado")
    void ocupacaoComReservado() throws Exception {
        biblioteca.emprestimos().emprestar("T4", "M1", DIA);
        biblioteca.emprestimos().reservar("H1", "M2", DIA);
        biblioteca.emprestimos().devolver("T4", DIA.plusDays(1)); // T4 fica RESERVADO
        biblioteca.emprestimos().emprestar("T1", "M3", DIA);

        assertEquals(1.0 / 5, relatorios.taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    // ---------------------------------------------------------------- itensMaisEmprestados

    @ParameterizedTest(name = "n = {0} é inválido")
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    @DisplayName("mais emprestados: n menor ou igual a zero é rejeitado")
    void maisEmprestadosRejeitaNInvalido(int n) {
        assertThrows(DadosInvalidosException.class, () -> relatorios.itensMaisEmprestados(n));
    }

    @Test
    @DisplayName("mais emprestados: ordena por quantidade e desempata pelo título sem caixa")
    void maisEmprestadosOrdenaEDesempata() throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        biblioteca.emprestimos().emprestar("T2", "M2", DIA);
        biblioteca.emprestimos().emprestar("T4", "M3", DIA);
        biblioteca.emprestimos().devolver("T4", DIA.plusDays(1));
        biblioteca.emprestimos().emprestar("T3", "M3", DIA.plusDays(2));
        // Dom Casmurro: 2; Batman: 1; auto da compadecida: 1.

        assertEquals(List.of("Dom Casmurro", "auto da compadecida", "Batman"),
                titulos(relatorios.itensMaisEmprestados(10)));
    }

    @ParameterizedTest(name = "pedindo {0}, recebe {1} itens")
    @CsvSource({
            "1, 1",
            "2, 2",
            "3, 3",
            "50, 3"
    })
    @DisplayName("mais emprestados: devolve no máximo n e nunca itens sem empréstimo")
    void maisEmprestadosLimita(int n, int esperados) throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        biblioteca.emprestimos().emprestar("T3", "M2", DIA);
        biblioteca.emprestimos().emprestar("T4", "M3", DIA);

        List<ItemView> resultado = relatorios.itensMaisEmprestados(n);
        assertEquals(esperados, resultado.size());
        assertTrue(resultado.stream().noneMatch(v -> v.codigo().equals("R1")));
    }

    @Test
    @DisplayName("mais emprestados: sem empréstimos, lista vazia")
    void maisEmprestadosSemEmprestimos() {
        assertEquals(List.of(), relatorios.itensMaisEmprestados(3));
    }

    @Test
    @DisplayName("mais emprestados: a visão reflete o estado no momento da consulta")
    void maisEmprestadosVisaoAtual() throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        ItemView domCasmurro = relatorios.itensMaisEmprestados(1).get(0);
        assertEquals(new ItemView("L1", "Dom Casmurro", "Machado", "Livro", 1899, 2, 1),
                domCasmurro);
    }

    // ---------------------------------------------------------------- usuariosComAtraso

    @Test
    @DisplayName("com atraso: data nula é rejeitada")
    void comAtrasoRejeitaDataNula() {
        assertThrows(DadosInvalidosException.class, () -> relatorios.usuariosComAtraso(null));
    }

    /*
     * Caso-limite novo (fronteira: o próprio dia previsto de devolução).
     * Na data prevista ainda não há atraso; só a partir do dia seguinte. Esta
     * partição separa "isBefore" de "!isAfter" na comparação de datas.
     */
    @ParameterizedTest(name = "consulta {0} dia(s) após o previsto → {1} usuário(s) em atraso")
    @CsvSource({
            "-1, 0",
            "0, 0",
            "1, 1",
            "30, 1"
    })
    @DisplayName("com atraso: só há atraso depois da data prevista")
    void comAtrasoNaFronteiraDoPrazo(int diasAposPrevisto, int esperados) throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        assertEquals(esperados,
                relatorios.usuariosComAtraso(PREVISTO.plusDays(diasAposPrevisto)).size());
    }

    @Test
    @DisplayName("com atraso: cada usuário uma vez, em ordem de matrícula, sem devolvidos")
    void comAtrasoSemRepetirEOrdenado() throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M3", DIA);
        biblioteca.emprestimos().emprestar("T2", "M3", DIA);
        biblioteca.emprestimos().emprestar("T3", "M1", DIA);
        biblioteca.emprestimos().emprestar("T4", "M2", DIA);
        biblioteca.emprestimos().devolver("T4", PREVISTO.plusDays(5)); // devolveu com atraso

        List<UsuarioView> atrasados = relatorios.usuariosComAtraso(PREVISTO.plusDays(10));

        assertEquals(List.of(new UsuarioView("M1", "Bia", true, 1),
                        new UsuarioView("M3", "Ana", true, 2)),
                atrasados);
    }

    @Test
    @DisplayName("com atraso: sem empréstimos, lista vazia")
    void comAtrasoSemEmprestimos() {
        assertEquals(List.of(), relatorios.usuariosComAtraso(PREVISTO.plusDays(1)));
    }

    // ---------------------------------------------------------------- todos

    @Test
    @DisplayName("relatórios não alteram o estado do sistema")
    void relatoriosSoLeem() throws Exception {
        biblioteca.emprestimos().emprestar("T1", "M1", DIA);
        biblioteca.emprestimos().emprestar("T4", "M2", DIA);
        biblioteca.acervo().baixarExemplar("T5");
        var itensAntes = biblioteca.acervo().listarItens();
        var usuariosAntes = biblioteca.usuarios().listarUsuarios();
        var emprestimosAntes = biblioteca.emprestimos().listarEmprestimosDoUsuario("M1");

        relatorios.emprestimosPorCategoria();
        relatorios.taxaDeOcupacaoDoAcervo();
        relatorios.itensMaisEmprestados(5);
        relatorios.usuariosComAtraso(PREVISTO.plusDays(1));

        assertEquals(itensAntes, biblioteca.acervo().listarItens());
        assertEquals(usuariosAntes, biblioteca.usuarios().listarUsuarios());
        assertEquals(emprestimosAntes, biblioteca.emprestimos().listarEmprestimosDoUsuario("M1"));
    }

    private static List<String> titulos(List<ItemView> itens) {
        return itens.stream().map(ItemView::titulo).toList();
    }
}
