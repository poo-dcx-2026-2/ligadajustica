package br.ufpb.dcx.poo.biblioteca;

import java.time.LocalDate;
import java.util.Map;

import br.ufpb.dcx.poo.biblioteca.contrato.Biblioteca;
import br.ufpb.dcx.poo.biblioteca.contrato.EmprestimoService;
import br.ufpb.dcx.poo.biblioteca.contrato.RelatorioService;

/**
 * Demonstração dos quatro relatórios da Entrega 3 sobre um acervo de quadrinhos.
 *
 * <p>Monta tudo em memória com datas fixas, sem ler nem gravar arquivos.</p>
 *
 * <pre>
 * mvn -B -q compile
 * java -cp target/classes br.ufpb.dcx.poo.biblioteca.DemoRelatorios
 * </pre>
 */
public final class DemoRelatorios {

    private static final LocalDate INICIO = LocalDate.of(2026, 11, 2);

    private DemoRelatorios() {
    }

    public static void main(String[] args) throws Exception {
        Biblioteca biblioteca = Fabrica.novaBiblioteca();
        popular(biblioteca);
        imprimirRelatorios(biblioteca.relatorios(),
                INICIO.plusDays(EmprestimoService.PRAZO_EM_DIAS + 3));
    }

    private static void popular(Biblioteca b) throws Exception {
        b.acervo().cadastrarItem("HQ-001", "Liga da Justiça: Origem", "Geoff Johns", "Quadrinhos", 2011);
        b.acervo().cadastrarItem("HQ-002", "a Torre de Babel", "Mark Waid", "quadrinhos", 2000);
        b.acervo().cadastrarItem("HQ-003", "Crise nas Infinitas Terras", "Marv Wolfman", "Quadrinhos", 1985);
        b.acervo().cadastrarItem("LV-001", "Enciclopédia DC", "Vários", "Livro", 2016);
        b.acervo().cadastrarItem("LV-002", "Arte dos Quadrinhos", "Will Eisner", "Livro", 1985);

        b.acervo().adicionarExemplar("HQ-001", "T-001");
        b.acervo().adicionarExemplar("HQ-001", "T-002");
        b.acervo().adicionarExemplar("HQ-002", "T-003");
        b.acervo().adicionarExemplar("HQ-003", "T-004");
        b.acervo().adicionarExemplar("LV-001", "T-005");
        b.acervo().adicionarExemplar("LV-002", "T-006");
        b.acervo().adicionarExemplar("LV-002", "T-007");
        b.acervo().baixarExemplar("T-007");

        b.usuarios().cadastrarUsuario("2026003", "Diana Prince");
        b.usuarios().cadastrarUsuario("2026001", "Bruce Wayne");
        b.usuarios().cadastrarUsuario("2026002", "Clark Kent");

        b.emprestimos().emprestar("T-001", "2026001", INICIO);
        b.emprestimos().emprestar("T-003", "2026002", INICIO);
        b.emprestimos().devolver("T-003", INICIO.plusDays(5));
        b.emprestimos().emprestar("T-003", "2026003", INICIO.plusDays(6));
        b.emprestimos().emprestar("T-002", "2026003", INICIO.plusDays(7));
        b.emprestimos().emprestar("T-005", "2026002", INICIO.plusDays(1));
        b.emprestimos().devolver("T-005", INICIO.plusDays(3));
    }

    private static void imprimirRelatorios(RelatorioService relatorios, LocalDate hoje) {
        System.out.println("== Empréstimos por categoria ==");
        relatorios.emprestimosPorCategoria().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> "  " + e.getKey() + ": " + e.getValue())
                .forEachOrdered(System.out::println);

        System.out.println("\n== Taxa de ocupação do acervo ==");
        System.out.printf("  %.1f%%%n", relatorios.taxaDeOcupacaoDoAcervo() * 100);

        System.out.println("\n== 3 itens mais emprestados ==");
        relatorios.itensMaisEmprestados(3).stream()
                .map(v -> "  " + v.codigo() + "  " + v.titulo()
                        + " (" + v.exemplaresDisponiveis() + "/" + v.totalDeExemplares()
                        + " disponíveis)")
                .forEachOrdered(System.out::println);

        System.out.println("\n== Usuários com atraso em " + hoje + " ==");
        relatorios.usuariosComAtraso(hoje).stream()
                .map(u -> "  " + u.matricula() + "  " + u.nome()
                        + " (" + u.emprestimosAtivos() + " empréstimo(s) ativo(s))")
                .forEachOrdered(System.out::println);
    }
}
