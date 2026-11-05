# Checklist de entrega — Capítulo II (ES II)

Baseado em [`docs/guia/PI_Guia_Completo_Entrega_ES2_v_final.pdf`](docs/guia/PI_Guia_Completo_Entrega_ES2_v_final.pdf).
Marque `[x]` conforme for concluindo (o GitHub mostra o progresso das caixas).

> **Organização:** tudo o que for entregue ao professor fica em [`docs/entregas/`](docs/entregas/), numa pasta por item (`01-bpmn/`, `02-stakeholders/`, …). A pasta `diagramas/` guarda só o que ainda está em elaboração; quando um item fica pronto, os arquivos dele vão para `docs/entregas/`.

> **Atenção:** no guia, o ✅ da coluna "Status" indica que a **aula** daquele item já aconteceu, não que o grupo já entregou.
> O "Diagnóstico" de cada item abaixo foi feito a partir do que existe neste repositório em **24/10/2026** e revisado em **28/10/2026** para o escopo vigente (itens 7 a 10 atualizados em **05/11/2026** com as atividades de aula), [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf). Os IDs de requisitos citados aqui seguem a numeração desse escopo.

## Resumo

| # | Item | Aula | Entrega | Situação no repositório |
|---|------|------|---------|-------------------------|
| 1 | Modelagem de Negócio (BPMN) | Sem. 2 | Parcial | ✅ AS-IS pronto em `docs/entregas/01-bpmn/` (.bpmn e .svg) |
| 2 | Stakeholders e necessidades | Sem. 3 | Parcial | ✅ Documento pronto em `docs/entregas/02-stakeholders/` (9 stakeholders, necessidades e dores) |
| 3 | Diagrama de Casos de Uso | Sem. 4 | Parcial | ✅ Diagramas prontos em `docs/entregas/03-casos-de-uso/` (visão geral + M01 a M12, UC01 a UC82, .drawio e PNG) |
| 4 | Requisitos (RF, RNF, RN, Restrições) | Sem. 5 | Parcial | ✅ Atende ao mínimo (21 RF · 8 RNF · 11 RN · 5 restrições); ajustes pontuais |
| 5 | Matriz de Poder × Interesse | Sem. 6 Ter | Parcial | ✅ Documento pronto em `docs/entregas/05-matriz-poder/` |
| 6 | Priorização (MoSCoW + Valor-Esforço) | Sem. 6 Qua | Parcial | ✅ Documento pronto em `docs/entregas/06-priorizacao/` |
| 7 | Gerenciamento de Requisitos | Sem. 12 · 20-21/10 | Final | ⚠️ Atividade de 04/11 feita (baseline v1.0 → v1.1, 2 pedidos de mudança); falta o texto do item |
| 8 | Diagrama de Sequência (UML) | Sem. 13 · 27-28/10 | Final | ⚠️ 2 diagramas prontos (UC27 e UC33) na atividade de 28/10; falta o fluxo de produção e levar para `docs/entregas/` |
| 9 | Diagrama de Atividades (UML) | Sem. 14 · 03-04/11 | Final | ⚠️ 2 diagramas prontos (UC27 e UC33) na oficina de 21/10; falta o fluxo de produção e entrega |
| 10 | Matriz de Rastreabilidade | Sem. 15 Ter · 10/11 | Final | ⚠️ Matriz do UC27 e do UC33 (9 linhas, CT01 a CT12) na atividade de 28/10; falta cobrir os demais RF |
| 11 | Definição do Sistema a partir dos Requisitos | Sem. 15 Qua · 11/11 | Final | ⚠️ Base pronta (seção 1.3 do escopo) |
| — | Diagrama de Classes (extra) | — | Final | ❌ Não iniciado |

**Entrega Final: Semana 16 · 17-18/11/2026** — precisa estar pronta para apresentar, não é rascunho.

---

## Parte 1 — Itens da Parcial (1 a 6), revisar para a Final

### 1. Modelagem de Negócio (BPMN) — processo AS-IS

Entrega: [`docs/entregas/01-bpmn/sabor_e_magia_pedido_AS-IS.bpmn`](docs/entregas/01-bpmn/sabor_e_magia_pedido_AS-IS.bpmn) (fonte, abre no bpmn.io)  
Figura: [`docs/entregas/01-bpmn/sabor_e_magia_pedido_AS-IS.svg`](docs/entregas/01-bpmn/sabor_e_magia_pedido_AS-IS.svg)

**Diagnóstico:** o BPMN original descreve o processo **com o CoreERP** (tarefas como "Baixar estoque pela ficha técnica", "Incluir na lista de compras (D1)", "Grande encomenda? (regra D2)", "Emitir NF-e/NFC-e"). Isso é um modelo **TO-BE**. O guia pede o **AS-IS**, ou seja, como a loja funciona **hoje**. O AS-IS foi adicionado em 28/10/2026, com pools de Cliente, Sabor e Magia e Fornecedor. Como o guia pede só o AS-IS, o TO-BE foi removido do repositório em 28/10/2026 (continua no histórico do Git: `git show 885982d:diagramas/01-bpmn/sabor_e_magia_pedido.bpmn`).

- [x] Modelar o processo AS-IS da Sabor e Magia (pedido por WhatsApp/Instagram → anotação no caderno → produção → entrega/retirada → pagamento), com base na entrevista de 01/10/2026
- [x] Raias com os papéis reais: Cliente, Atendimento (Leonor), Produção/Estoque (José), Administrativo (Lucas), Entrega
- [x] Evidenciar as dores no diagrama (anotações): estoque "de cabeça", cardápio em PDF, personalização que se perde, entrega sem controle de custo
- [x] Exportar o diagrama em PNG/SVG para colocar no documento (SVG)

### 2. Levantamento de stakeholders e necessidades

Entrega: [`docs/entregas/02-stakeholders/Levantamento_de_Stakeholders_CoreERP_G02.pdf`](docs/entregas/02-stakeholders/Levantamento_de_Stakeholders_CoreERP_G02.pdf) (editável: [`.docx`](docs/entregas/02-stakeholders/Levantamento_de_Stakeholders_CoreERP_G02.docx)), concluído em 28/10/2026. Mapa com 9 stakeholders (4 da loja e 5 externos) e, para cada um, função, necessidades do dia a dia e quadro "dor atual × como o CoreERP resolve".  
Fonte anterior: Quadro 1, seção 7 de [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf)

**Diagnóstico:** o quadro lista descrição e responsabilidades, mas não traz as **necessidades na linguagem do stakeholder**, que é o que o guia pede. No escopo vigente, os papéis já batem com a entrevista:

| Fonte | Lucas | José | Leonor | Administrador do sistema |
|-------|-------|------|--------|--------------------------|
| Entrevista (Requisitos_RevisaoMarlon) | Administrativo, dono/decisor | Banco, estoque e produção | Atendimento WhatsApp/Instagram | — |
| Quadro 1 (escopo vigente) | Responsável administrativo, decisor do piloto | Estoque e produção (Operacional) | Atendimento (Operacional) | Equipe do projeto (Super Admin) |

- [x] Resolver a inconsistência de papéis e alinhar com o item 5 (resolvido no escopo vigente; a versão anterior tinha Lucas como contador, Leonor como proprietária e "Matheus" como administrador)
- [x] Adicionar a coluna **"Necessidade (na linguagem dele)"**, usando falas da entrevista. Ex.: Lucas: *"Recebo pedidos por WhatsApp e anoto em meu caderno… não tenho controle de estoque, vai tudo de cabeça"*
- [x] Nomear os "Usuários operacionais" ou fundir com as linhas de José e Leonor (fundidos no escopo vigente)
- [x] Avaliar incluir **Fornecedores** (estavam na versão anterior e são afetados por contas a pagar e pelo D1) e **Clientes finais** (sofrem com o cardápio em PDF). Incluídos, junto com Colaboradores, Entregadores, SEFAZ e Contador

### 3. Diagrama de Casos de Uso

Entrega: [`docs/entregas/03-casos-de-uso/CasosDeUso_CoreERP.drawio`](docs/entregas/03-casos-de-uso/CasosDeUso_CoreERP.drawio), com um PNG por página em [`png/`](docs/entregas/03-casos-de-uso/png/)
Rascunhos (versões anteriores): [`rascunhos/Diagrama_CasosDeUso.drawio`](diagramas/03-casos-de-uso/rascunhos/Diagrama_CasosDeUso.drawio), [`rascunhos/CasosDeUso_por_modulo.drawio`](diagramas/03-casos-de-uso/rascunhos/CasosDeUso_por_modulo.drawio) e [`rascunhos/Novo_Modelo.gaphor`](diagramas/03-casos-de-uso/rascunhos/Novo_Modelo.gaphor)

**Diagnóstico:** feito a partir do escopo vigente (módulos, RF e RN), sem usar as telas do protótipo. São 14 páginas: visão geral dos módulos e uma página por módulo (o M05 em duas partes), com 82 casos de uso numerados de UC01 a UC82 para a matriz de rastreabilidade (item 10). As associações são setas ator → caso de uso, as linhas são ortogonais e alinhadas à grade, e casos de outro módulo aparecem em cinza tracejado com o módulo de origem.

- [x] Cobrir todos os módulos (M01 a M12 do escopo)
- [x] Remover o caso **"Calculo de rota"**: roteirização automática está **fora do escopo** (seção 1.3)
- [x] Sem o ator **"Gateway Pagamento"**: pagamento online está fora desta versão (o Gaphor antigo ficou só como rascunho)
- [x] Sem o ator **"Cliente"**: nesta versão quem registra o pedido é o operador (catálogo web é melhoria futura)
- [x] Atores padronizados conforme a RN01 (Operacional, Administrativo, Super Admin), com generalização entre eles, mais os externos SEFAZ e impressora térmica
- [x] "Página-4" vazia descartada junto com a versão antiga
- [x] Versão oficial definida; as outras foram para `rascunhos/`
- [x] Exportar PNG de cada página para o documento

### 4. Requisitos (RF, RNF, RN, Restrições)

Fonte vigente: seção 5 de [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf). A tabela de [`docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf`](docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf) usa a numeração antiga (18 RF, 9 RNF) e fica como histórico para o item 7.

**Mínimo do guia:** 5+ RF · 3+ RNF · 2+ RN · 1+ Restrição.

- [x] RF: 21 (RF01 a RF21)
- [x] RNF: 8 (RNF01 a RNF08)
- [x] RN: 11 (RN01 a RN11)
- [x] Restrições: 5 (Prazo, Infraestrutura, Custo, Tecnologia, Legislação)
- [x] **Catálogo digital** fora da lista de RF (no escopo vigente aparece só como melhoria futura, itens 1.3 e 1.5); registrar a retirada no item 7
- [x] Numeração de RNF sem lacunas (renumerados de RNF01 a RNF08 no escopo vigente); registrar a renumeração no item 7
- [ ] Tornar os RNF mensuráveis onde der (ex.: tempo de resposta, RPO/RTO do backup; a versão anterior tinha "perda máxima de 24 h e retorno em até 4 h")
- [ ] Confirmar com o cliente as regras marcadas "a confirmar" (RN05, RN08, RN09, RN10)

### 5. Matriz de Poder × Interesse

Entrega: [`docs/entregas/05-matriz-poder/Matriz_Expectativa_x_Poder_CoreERP_G02.pdf`](docs/entregas/05-matriz-poder/Matriz_Expectativa_x_Poder_CoreERP_G02.pdf) (editável: [`.docx`](docs/entregas/05-matriz-poder/Matriz_Expectativa_x_Poder_CoreERP_G02.docx)), concluído em 28/10/2026.

**Diagnóstico:** o documento usa o nome **Expectativa × Poder**; a seção 2.1 explica que "expectativa" corresponde ao eixo "interesse" do guia. Os 9 stakeholders do item 2 estão nos 4 quadrantes (Figura 1 e Quadro 1), com justificativa de cada posição, a principal expectativa de cada um e a estratégia por quadrante (Quadro 2).

- [x] Montar a matriz 2×2 com os quatro quadrantes: **Gerenciar de perto** (alto poder, alto interesse) · **Manter satisfeito** (alto poder, baixo interesse) · **Manter informado** (baixo poder, alto interesse) · **Monitorar** (baixo poder, baixo interesse)
- [x] Posicionar todos os stakeholders do item 2
- [x] Mapear as **expectativas** de cada stakeholder (o guia exige isso)
- [x] Incluir a figura e uma tabela de apoio no documento

### 6. Priorização (MoSCoW + Valor × Esforço)

Entrega: [`docs/entregas/06-priorizacao/Priorizacao_de_Requisitos_CoreERP_G02.pdf`](docs/entregas/06-priorizacao/Priorizacao_de_Requisitos_CoreERP_G02.pdf) (editável: [`.docx`](docs/entregas/06-priorizacao/Priorizacao_de_Requisitos_CoreERP_G02.docx)), concluído em 28/10/2026.

**Diagnóstico:** os 21 RF foram classificados em 15 Must, 4 Should e 2 Could (Quadro 1), com 10 itens Won't tirados dos itens 1.3 e 1.5 do escopo (Quadro 2). Os RNF e as RN herdam a prioridade dos RF a que se aplicam (Quadro 3). Na matriz Valor × Esforço (Quadro 4 e Figura 1), ficaram 11 ganhos rápidos, 3 grandes apostas, 6 de preenchimento e 1 em "Evitar" (RF09). As notas são estimativa da equipe e precisam ser validadas com Lucas (R06).

- [x] Classificar **todos os RF** em Must / Should / Could / Won't. Ponto de partida: a seção 5.2 do escopo vigente já separa **Essenciais** (RF01 a RF07, RF10 a RF14, RF16, RF17 e RF19) e **Complementares** (RF08, RF09, RF15, RF18, RF20 e RF21); o catálogo web (item 1.5) entra como Won't nesta versão
- [x] Atribuir **Valor** e **Esforço** (ex.: escala 1 a 5) a cada RF
- [x] Montar a matriz Valor × Esforço (Quick wins · Grandes apostas · Preenchimento · Evitar)
- [x] Justificar em 1 linha as prioridades dos diferenciais (RF13 = D1, RF14 = D2)
- [x] Conferir se MoSCoW e Valor × Esforço são coerentes entre si

### Documento único da Parcial

- [ ] Os 6 itens reunidos em **um único documento**
- [ ] PDF entregue salvo em `docs/entregas/` (ex.: `Entrega2_Parcial_CoreERP.pdf`)
- [ ] Feedback do professor registrado (o arquivo `Requisitos_CoreERP-RevisaoMarlon.pdf` indica que já houve uma revisão)

---

## Parte 2 — Itens novos da Final (7 a 11)

### 7. Gerenciamento de Requisitos

O repositório já tem quatro versões dos requisitos, que servem de histórico:

| Versão | Data | Arquivo |
|--------|------|---------|
| v1 | 01/10/2026 | `docs/escopo/versoes-anteriores/CoreERP_Escopo-ATUALIZADO.pdf` (B2C, catálogo web) |
| v2 | 03/10/2026 | `docs/requisitos/versoes-anteriores/Requisitos.pdf` |
| v3 | 10/10/2026 | `docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf` e `docs/escopo/versoes-anteriores/Grupo02_Escopo_e_Prototipagem_Sabor_e_Magia.pdf` (desktop, execução local; mesma numeração) |
| v4 | _a preencher_ | [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf) (**vigente**) |

Mudanças já identificadas entre a v3 e a v4:

- RF reescritos no formato "O sistema deve…" e renumerados de 18 para 21
- RF01 Catálogo digital → saiu da lista de RF (continua como melhoria futura, itens 1.3 e 1.5)
- RF04 Gestão financeira → dividido em RF03 Contas a pagar, RF04 Contas a receber e RF05 Fluxo de caixa
- RF14 Relatórios e painéis → dividido em RF15 Relatórios gerenciais e RF16 Dashboard gerencial
- RF15 Usuários, papéis e auditoria → dividido em RF17 Usuários e papéis e RF18 Auditoria
- Nova ordem de desenvolvimento na seção 5.2: requisitos Essenciais × Complementares
- RNF renumerados sem lacunas (RNF01 a RNF08); "Execução local" (antigo RNF02) passou a ser tratada na restrição de Infraestrutura
- Restrições: Escopo, Restrição tripla e Qualidade passaram para os riscos R01 e R04; entraram Custo, Tecnologia e Legislação
- Quadro de stakeholders alinhado com a entrevista (Lucas administrativo, José estoque e produção, Leonor atendimento)

Mudanças já identificadas entre a v1 e a v3:

- RF01 Catálogo digital → passou a ser melhoria futura
- RF05 Pagamento online por link → registro manual dos pagamentos recebidos fora do sistema
- RF08 Emissão via emissor de terceiros por API → biblioteca de código aberto
- RNF01 Plataforma híbrida/responsiva → plataforma desktop
- RNF02 Catálogo externo por proxy/IP estático → execução 100% local
- RNF03 (HTTPS) e RNF07 (desempenho do catálogo) → removidos
- Novos: RF17 (RH/DP), RF18 (Fiscal e contábil), RNF11 (atualização de regras fiscais), RN11 (registro de pagamentos)

Atividade de aula de 04/11/2026 (parte 2, aplicada ao PI): [`docs/atividades/entregas/2026-11-04-gerenciamento-requisitos-parte2/`](docs/atividades/entregas/2026-11-04-gerenciamento-requisitos-parte2/)
- Contém a baseline v1.0, com RF01 a RF21 e RN01 a RN11 aprovados em 28/10.
- Registra dois pedidos de mudança, cada um com análise de impacto em requisitos, casos de uso, atividades, sequência e testes:
  - PI-PM-01 (catálogo por link, pedido do Lucas): adiado, classificado como Won't.
  - PI-PM-02 (observação por item impressa na comanda, pedido da Leonor): aprovado, classificado como Should.
- O PI-PM-02 gerou a baseline v1.1.
- Os pedidos estão registrados na planilha [`Registro_Pedidos_de_Mudanca_CoreERP.xlsx`](docs/atividades/entregas/2026-11-04-gerenciamento-requisitos-parte2/Registro_Pedidos_de_Mudanca_CoreERP.xlsx).

Checklist:

- [ ] Definir o padrão de identificação e versionamento (ID, versão, status: Proposto / Aprovado / Implementado / Removido). A atividade de 04/11 já usa IDs de pedido (PI-PM-01, PI-PM-02) e versões de baseline (v1.0, v1.1); falta o status de cada requisito
- [ ] Montar o **histórico de mudanças** (tabela: data, requisito, mudança, motivo, quem solicitou, quem aprovou) com as mudanças acima. A atividade de 04/11 tem só v1.0 → v1.1; faltam as mudanças entre a v1 e a v4
- [x] Registrar pedidos de mudança com quem pediu, poder, MoSCoW, impacto e decisão justificada (PI-PM-01 e PI-PM-02, atividade de 04/11)
- [ ] Descrever o **processo de controle de mudanças** (como uma mudança é solicitada, analisada quanto ao impacto, aprovada e comunicada). Base: os 6 passos da atividade de 04/11 (registrar → ver quem decide → analisar impacto → priorizar → decidir → atualizar baseline)
- [x] Indicar a ferramenta usada: planilha de registro de pedidos de mudança, mais o histórico deste repositório Git
- [ ] Explicar a origem de cada requisito (Entrevista × Proposta da equipe), como já era feito na v1

### 8. Diagrama de Sequência (UML)

Atividade de aula de 27-28/10/2026: [`docs/atividades/entregas/2026-10-28-sequencia-matriz/`](docs/atividades/entregas/2026-10-28-sequencia-matriz/)
- Diagramas: `Sequencia01_RegistrarPedido` (UC27) e `Sequencia02_ConcluirPedido` (UC33), em `.drawio` e `.jpg`.
- Documento preenchido: [`ES2_Atividade_Sequencia_Matriz_CoreERP_G02.docx`](docs/atividades/entregas/2026-10-28-sequencia-matriz/ES2_Atividade_Sequencia_Matriz_CoreERP_G02.docx), com a descrição dos dois casos de uso, os participantes e as tabelas de mensagens.

- [x] Escolher os fluxos (sugestão: 2 ou 3 dos mais importantes)
  - [x] Registrar pedido com sinal: verificação de "grande encomenda" (RN02) no Sequencia01 e cálculo do saldo (RN04) no Sequencia02, com exceção autorizada pelo Administrativo
  - [ ] Pedido entra em produção: baixa de estoque pela ficha técnica (RN03), alerta de estoque insuficiente (RN10) e impressão da comanda (RF10)
  - [ ] Opcional: gerar lista de compras guiada por pedidos futuros (D1 / RF13)
- [x] Usar lifelines coerentes com os casos de uso (atores → `:TelaPedido` → `:ControlePedido` → `:BancoDeDados`)
- [x] Mostrar mensagens síncronas/assíncronas, retornos e fragmentos `alt`/`opt`/`loop` quando houver decisão (`alt` e `opt`, inclusive aninhados; ainda sem `loop`)
- [ ] Levar os diagramas prontos para `docs/entregas/08-sequencia/` (hoje estão na pasta da atividade)

### 9. Diagrama de Atividades (UML)

Oficina de 21/10/2026: [`docs/atividades/entregas/2026-10-21-diagramas-atividades/`](docs/atividades/entregas/2026-10-21-diagramas-atividades/) (`.drawio` e `.jpg`)

| Diagrama | Caso de uso | Raias | Decisões |
|----------|-------------|-------|----------|
| `Atividades01_RegistrarPedido` | UC27 | Cliente, Operacional, Sistema CoreERP | Cliente cadastrado? · Item personalizado? · Dia com capacidade disponível? · Aceitar outra data? · Grande encomenda? |
| `Atividades02_ConcluirPedido` | UC33 | Cliente, Operacional, Administrativo, Sistema CoreERP | Saldo zerado? · Pagar o saldo agora? · Autorizar exceção? |

Os dois diagramas são as duas pontas do pedido. Ainda falta o meio do fluxo: produção, estoque e entrega.

- [x] Diagramas de atividades do registro (UC27) e da conclusão (UC33) do pedido, com raias, decisões, nó inicial e nós finais
- [ ] Modelar o fluxo do pedido com **raias (swimlanes) por responsável**: Atendimento, Cozinha/Produção, Estoque, Financeiro, Entrega (o BPMN TO-BE removido do item 1 serve de base; recupere com `git show 885982d:diagramas/01-bpmn/sabor_e_magia_pedido.bpmn`)
- [ ] Incluir as decisões que faltam (estoque suficiente? entrega ou retirada? cliente quer NF?) e fork/join se houver paralelismo; "grande encomenda?" já está no Atividades01
- [ ] Coerência com o fluxo de status: Aguardando Pagamento/Aprovação → Em Produção → Pronto → Em Rota → Concluído (hoje só as pontas "Aguardando Pagamento/Aprovação" e "Concluído" aparecem)
- [ ] Levar os diagramas prontos para `docs/entregas/09-atividades/` (hoje estão na pasta da oficina)

### 10. Matriz de Rastreabilidade

Primeira versão: seções 9 a 11 do documento da [atividade de 28/10](docs/atividades/entregas/2026-10-28-sequencia-matriz/ES2_Atividade_Sequencia_Matriz_CoreERP_G02.docx).
- **Matriz:** 9 linhas para o UC27 e o UC33 (RF11, RF01, RF12, RF07 duas vezes, RF06, RF04, RF18 e RF09). Colunas: RF · RN · Caso de uso · Atividades · Sequência · Teste.
- **Casos de teste:** CT01 a CT12, um por guarda.
- **Análise de impacto:** mudança de exemplo "pedido acima de R$ 500 precisa de aprovação do Administrativo".

- [x] Matriz e casos de teste dos dois casos de uso diagramados (UC27 e UC33)
- [ ] Tabela com uma linha por requisito (RF e RN, e RNF quando fizer sentido); hoje cobre 8 dos 21 RF
- [ ] Colunas: Requisito · Origem (stakeholder/entrevista) · Caso de Uso · Diagrama de Sequência · Diagrama de Atividades · Tela do protótipo · Prioridade (MoSCoW); faltam Origem, Tela e Prioridade
- [ ] Nenhum requisito sem diagrama e nenhum caso de uso sem requisito (verificar os dois sentidos)
- [ ] Atualizar depois de qualquer mudança feita no item 7

### 11. Definição do Sistema a partir dos Requisitos

Base existente: seções 1.3 (dentro/fora do escopo), 1.4 (premissas) e 4 (macro funções) do escopo vigente.

- [ ] Delimitar formalmente **o que o sistema cobre** e **o que não cobre**, citando os IDs dos requisitos
- [ ] Listar os módulos (M01 a M12) com os requisitos atendidos por cada um
- [ ] Relacionar com a priorização (Must = núcleo da versão; Won't = fora)
- [ ] Revisar premissas e restrições à luz de tudo o que foi levantado

### Extra — Diagrama de Classes

Matéria do Prof. Furgeri, mas o Prof. Marlon pediu acesso para análise.

- [ ] Diagrama de classes do domínio (Pedido, ItemPedido, Produto, FichaTecnica, Insumo, Estoque, Cliente, Pagamento, Entrega, Usuario/Papel, RegraNegocio, …)
- [ ] Salvar em `diagramas/extra-classes/`

---

## Parte 3 — Fechamento da Entrega Final (17-18/11)

- [ ] Capítulo II completo com os itens 1 a 11 em **um único documento**
- [ ] Itens da Parcial revisados conforme o feedback do professor
- [ ] Numeração e nomes consistentes em todo o documento (IDs de RF/RNF/RN, atores, módulos, status do pedido)
- [ ] Todas as figuras legíveis, numeradas, com legenda e fonte ("Fonte: elaborado pelos autores")
- [ ] Formatação ABNT/padrão FATEC conferida
- [ ] Revisão ortográfica
- [ ] PDF final salvo em `docs/entregas/` (ex.: `Entrega3_Final_CoreERP.pdf`)
- [ ] Apresentação preparada para a Semana 17 (23-27/11), com divisão de falas entre os integrantes
