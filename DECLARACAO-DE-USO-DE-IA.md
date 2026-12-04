# Declaração de uso de ferramentas de IA

Preencha e mantenha atualizado até a entrega final. A ausência da declaração, ou uma
declaração que não corresponde ao histórico do repositório, é tratada como problema de
autoria.

Usar IA não reduz a nota. Não conseguir explicar, testar e adaptar o que foi entregue,
sim.

## Equipe

| Nome                   | Matrícula   |
|------------------------|-------------|
| Eduardo Ferreira Grisi | 20250114025 |
| Guilherme da Silva Virginio| 20250144946|

Inclua uma linha para cada integrante da equipe.

## Uso declarado

Uma linha por uso relevante. Se não houve uso, escreva "Não houve uso de ferramentas de IA".

| Data | Ferramenta | Finalidade | Arquivos/trechos afetados | O que foi revisado e alterado por vocês |
|---|---|---|---|---|
| 2026-10-02 | OpenAI Codex | Modelar usuários por matrícula, implementar cadastro, busca e listagem, e ampliar testes de isolamento e casos inválidos | `src/main/java/br/ufpb/dcx/poo/biblioteca/dominio/Usuario.java`; `src/main/java/br/ufpb/dcx/poo/biblioteca/inicial/UsuariosEmMemoria.java`; `src/test/java/br/ufpb/dcx/poo/biblioteca/UsuarioTest.java`; `src/test/java/br/ufpb/dcx/poo/biblioteca/FabricaTest.java` |Codex executado mvn -B verify: 29 testes aprovados, sem falhas, erros ou testes ignorados. A equipe revisou manualmente o projeto e os testes; com apoio do Codex, as falhas identificadas foram corrigidas. A equipe conferiu as alterações e validou o resultado com os testes.
| 2026-11-13 | OpenAI Codex | Implementar serviços de empréstimo, devolução e reserva; baixa e situação de usuários; persistência segura; extensão de classificação etária; acrescentar testes e atualizar design | `src/main/java/br/ufpb/dcx/poo/biblioteca/dominio/`; `src/main/java/br/ufpb/dcx/poo/biblioteca/inicial/`; `src/main/java/br/ufpb/dcx/poo/biblioteca/extensao/quadrinhos/`; `src/test/java/br/ufpb/dcx/poo/biblioteca/Entrega2Test.java`; `PersistenciaBibliotecaTest.java`; `QuadrinhosExtensionTest.java`; `docs/decisoes.md`; `docs/modelo.puml`; `docs/modelo.png`; `README.md`; `.gitignore` | Codex implementou as mudanças e executou `mvn -B verify`: 53 testes aprovados, sem falhas, erros ou testes ignorados. A equipe ainda deve revisar e adaptar as alterações e registrar suas revisões por PR conforme a rubrica. |
| 2026-12-03 | Claude (Anthropic) | Implementar os quatro relatórios da Entrega 3 com Streams, escrever `RelatoriosTest` (parametrizados e casos-limite), criar `DemoRelatorios`, centralizar a conversão de visões em `Visoes`, corrigir nomes totalmente qualificados, conferir os ajustes da devolutiva da Entrega 2 e atualizar a documentação | `src/main/java/br/ufpb/dcx/poo/biblioteca/inicial/RelatoriosEmMemoria.java`; `inicial/Visoes.java`; `inicial/AcervoEmMemoria.java`; `inicial/UsuariosEmMemoria.java`; `inicial/EmprestimosEmMemoria.java`; `inicial/BibliotecaInicial.java`; `DemoRelatorios.java`; `src/test/java/br/ufpb/dcx/poo/biblioteca/RelatoriosTest.java`; `src/test/java/br/ufpb/dcx/poo/biblioteca/PersistenciaBibliotecaTest.java`; `docs/decisoes.md`; `docs/resposta-devolutivas.md`; `docs/modelo.puml`; `README.md` | A suíte completa (82 testes) foi executada com sucesso pela ferramenta, e três mutações feitas à mão foram detectadas pelos testes novos. A equipe ainda deve revisar, rodar `mvn -B verify` localmente, dividir o trabalho em PRs próprios revisados e preencher esta coluna com o que conferiu e alterou. |

## Compromisso

Ao entregar, a equipe declara que:

- entende cada trecho do código entregue e consegue explicá-lo oralmente;
- testou o que foi gerado, e não apenas verificou que compila;
- adaptou o que foi gerado ao contrato e às decisões de design do projeto;
- (o item sobre alteração individual na defesa da Entrega 3 não se aplica neste semestre).

Assinaturas (preencher por cada integrante, após revisão; nome, data e assinatura):
Eduardo Grisi 02/10/26
Guilherme Virginio 02/10/26
