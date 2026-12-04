# Decisões de design — Entregas 2 e 3

## Composição em vez de herança

Um `Item` compõe seus `Exemplar`s: cada exemplar tem tombo, status e ciclo de vida próprios, mas não faz sentido existir sem o item ao qual pertence. Rejeitamos modelar `Exemplar` como subclasse de `Item`, pois um exemplar não é substituível por uma edição do catálogo e herdaria atributos que não identificam uma cópia física. `Emprestimo` e `Reserva` também mantêm referências aos objetos de domínio envolvidos, em vez de copiar seus dados para estruturas soltas.

## GRASP Information Expert: empréstimo

Antes, a operação ficaria responsável por calcular e validar todas as datas. Agora `Emprestimo` conhece a data de retirada, calcula o vencimento usando a constante do contrato e valida a devolução antes de alterar seu estado. Rejeitamos concentrar essa lógica em `EmprestimosEmMemoria`; a entidade tem os dados necessários, o que aumenta coesão e reduz acoplamento do serviço a detalhes de prazo.

## GRASP Information Expert: usuário

`Usuario` mantém a quantidade de empréstimos ativos e executa suas transições de ativação. A desativação consulta esse estado na própria entidade e impede a operação quando há empréstimo em aberto. Rejeitamos manter esse contador somente no serviço, pois isso espalharia atualização e validação entre cadastro, empréstimo, devolução e persistência. A operação que devolve um exemplar atualiza o usuário correspondente; o carregamento reconstrói o contador a partir dos empréstimos ativos.

## GRASP Controller e Facade

`BibliotecaInicial` é a fachada que implementa `Biblioteca`, monta os serviços e injeta neles um único `ContextoBiblioteca`. Os clientes começam por `Fabrica.novaBiblioteca()` e acessam os serviços pela fachada; não recebem os mapas internos nem as classes de persistência. Rejeitamos permitir que a camada de interface futura acesse entidades e coleções diretamente, porque isso ampliaria o acoplamento e dificultaria trocar a implementação em memória.

## GRASP Information Expert: fila de reservas

Cada `Reserva` possui identidade, situação e, quando atendida parcialmente pela fila, o tombo separado. O contexto mantém a ordem de registro e coordena a atribuição do exemplar mais antigo ainda aguardando. Rejeitamos representar reservas como pares de texto sem identidade, pois isso não permitiria atender, cancelar ou persistir corretamente cada reserva.

## Persistência separada do domínio

`PersistenciaBiblioteca` lê e grava registros em `dados/biblioteca.dat`; nenhuma entidade de domínio realiza E/S. O carregamento reconstrói primeiro um contexto temporário e só substitui o estado ativo quando todas as linhas e referências são válidas. A escrita usa arquivo temporário e troca atômica quando o sistema de arquivos permite. Rejeitamos atualizar as entidades conforme cada linha é lida, pois um arquivo corrompido deixaria a biblioteca parcialmente carregada.

## Reservas de usuário desativado

Ao desativar um usuário sem empréstimos ativos, cancelamos suas reservas ainda ativas. Se uma delas já tinha exemplar separado, a cópia passa à próxima reserva sem exemplar separado; se não houver outra, volta a disponível. Escolhemos cancelar para que uma reserva não bloqueie exemplares para uma conta que não pode emprestá-los. Rejeitamos manter essas reservas suspensas, o que exigiria uma regra adicional de retomada e ordenação quando o usuário fosse reativado.

## Extensão autoral de quadrinhos

Idade do usuário e classificação indicativa do item são metadados opcionais das entidades de domínio, configurados pelo serviço autoral em `extensao/quadrinhos`. `RegraClassificacaoEtaria` aplica a restrição antes de criar o empréstimo; quando o item tem classificação, idade ausente ou abaixo dela impede a retirada. O contrato congelado não ganha campos nem métodos, e itens sem classificação continuam usando as regras comuns. Essa extensão fica separada para que o núcleo possa ser testado contra o contrato e a regra própria possa ter seus próprios testes.

---

# Entrega 3 — relatórios

## Relatórios só leem o contexto compartilhado

**Contexto.** Os quatro relatórios precisam enxergar o mesmo estado usado por acervo, usuários e empréstimos, inclusive depois de `carregar()`. **Decisão.** `RelatoriosEmMemoria` recebe o mesmo `ContextoBiblioteca` injetado pela fachada e só percorre as coleções; nenhum relatório chama métodos que alteram entidades. **Alternativa rejeitada.** Manter contadores próprios (por exemplo, quantos empréstimos cada item já teve) atualizados a cada operação de empréstimo, o que duplicaria estado e criaria mais um lugar para ficar inconsistente após o carregamento. **Consequência.** Cada consulta percorre todos os empréstimos (custo linear), o que é aceitável para um acervo em memória; o teste `relatoriosSoLeem` verifica que o estado não muda.

## Conversão para visões centralizada em `Visoes`

**Contexto.** `AcervoEmMemoria` e `UsuariosEmMemoria` tinham cada um seu `paraView`, e os relatórios precisariam de uma terceira cópia. **Decisão.** A conversão de `Item` para `ItemView` e de `Usuario` para `UsuarioView` foi movida para a classe `Visoes`, usada pelos três serviços. **Alternativa rejeitada.** Copiar o método para os relatórios (cheiro de código duplicado) ou colocar a conversão nas entidades, o que faria o domínio depender do pacote `contrato`. **Consequência.** As visões devolvidas pelos relatórios são idênticas às das consultas comuns e refletem o estado no momento da consulta.

## `emprestimosPorCategoria`: Streams

**Contexto.** Agrupar empréstimos por categoria, ignorando caixa. **Decisão.** Pipeline `map` (categoria do item) → `filter` (descarta categoria ausente) → `map` (minúsculas, `Locale.ROOT`) → `groupingBy(identity(), counting())`. **Alternativa rejeitada.** Laço com `Map.merge`, que exige um mapa mutável de fora do laço e mistura a regra de agrupamento com a mecânica de acumular. **Consequência.** Cada linha é uma ideia; categorias sem empréstimo não aparecem porque nunca entram no fluxo. Itens cadastrados sem categoria são ignorados, porque `groupingBy` não aceita chave nula e o contrato não define um nome para "sem categoria" (registrado como limitação no README).

## `taxaDeOcupacaoDoAcervo`: Streams com um método auxiliar

**Contexto.** Dividir exemplares `EMPRESTADO` pelos que estão em circulação (todos menos `INDISPONIVEL`). **Decisão.** Um auxiliar `contarExemplares(Predicate<StatusExemplar>)` faz `map(getStatus) → filter → count`, chamado duas vezes; a guarda de zero fica fora do Stream. **Alternativa rejeitada.** Um único laço com dois contadores, mais rápido por percorrer uma vez só, mas com estado mutável e duas regras misturadas. **Consequência.** O cálculo se lê como a definição do enunciado; percorre os exemplares duas vezes, o que não importa nesta escala. `RESERVADO` conta no denominador, porque o exemplar está em circulação.

## `itensMaisEmprestados`: Streams com comparador nomeado

**Contexto.** Ordenar por quantidade decrescente, desempatar pelo título sem caixa e limitar a `n`. **Decisão.** Contagem por `groupingBy(identity(), counting())` em `Map<Item, Long>` e, depois, `sorted(MAIS_EMPRESTADO_PRIMEIRO) → limit(n) → map(Visoes::deItem)`. O comparador é uma constante nomeada que acrescenta o código como terceiro critério, para que a ordem seja determinística mesmo com títulos iguais. **Alternativa rejeitada.** Escrever o comparador inteiro dentro do `sorted`, o que deixaria o pipeline com cinco linhas de critério no meio. **Consequência.** Itens sem empréstimo não aparecem porque não entram no mapa de contagem; `n` maior que o número de itens devolve os que houver, porque `limit` não completa a lista.

## `usuariosComAtraso`: Streams

**Contexto.** Usuários com ao menos um empréstimo ativo vencido, sem repetição e em ordem de matrícula. **Decisão.** `filter(isAtivo) → filter(previsto.isBefore(data)) → map(getUsuario) → distinct() → sorted(matricula) → map(Visoes::deUsuario)`. Usa `isBefore`, a mesma regra de `listarAtrasados`, de modo que no próprio dia previsto ainda não há atraso. **Alternativa rejeitada.** Laço com um `Set` auxiliar para evitar repetidos. **Consequência.** `distinct` funciona por identidade da entidade `Usuario`, que é única por matrícula no contexto.
