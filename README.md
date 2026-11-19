# CoreERP — PI de Engenharia de Software II

Repositório da disciplina de **Engenharia de Software II** referente ao **Projeto Interdisciplinar (PI)** do 3º semestre de Análise e Desenvolvimento de Sistemas da **FATEC Indaiatuba "Dr. Archimedes Lammoglia"**.

> 👉 **Entrega Final (18/11/2026):** [`Entrega Completa - Engenharia de Software 2/`](Entrega%20Completa%20-%20Engenharia%20de%20Software%202/). O arquivo principal é o `CoreERP_G02_Entrega_Final_ESII_BD.pdf`, documento único de ES II e Banco de Dados no modelo do professor. O [`LEIAME.md`](Entrega%20Completa%20-%20Engenharia%20de%20Software%202/LEIAME.md) da pasta mostra a estrutura e onde cada correção da entrega Parcial entrou.

---

## Sobre o projeto

O **CoreERP** é uma plataforma de gestão empresarial (ERP desktop de retaguarda) para pequenos comércios do ramo alimentício. Roda **localmente**, na rede do próprio comércio, sem hospedagem externa.

**Cliente piloto:** Sabor e Magia, loja de doces e confeitaria (MEI). Hoje os pedidos chegam pelo WhatsApp e pelo Instagram e são anotados em caderno, o estoque é controlado de memória e o cardápio é enviado em PDF.

**Diferenciais:**

| ID | Diferencial | Resumo |
|----|-------------|--------|
| D1 | Compras guiadas por pedidos futuros | Cruza pedidos agendados, fichas técnicas e estoque e gera a lista de compras com data-limite e alerta de ruptura. |
| D2 | Motor de regras configurável | Percentual de sinal, critério de grande encomenda, gatilho de baixa de estoque e permissões ajustáveis sem alterar código. |
| D3 | Margem real por pedido | Insumos, embalagem, taxas da forma de pagamento, custo de entrega e imposto estimado. |
| D4 | Personalização que chega à cozinha | Adicionar ou remover ingrediente ajusta preço, estoque e comanda impressa juntos. |

**Requisitos (baseline v1.2, 17/11/2026):** 21 RF · 9 RNF · 14 RN · 5 restrições.

**Fluxo de status do pedido:** Aguardando Pagamento/Aprovação → Em Produção → Pronto → Em Rota → Concluído (cancelamento possível a qualquer momento; retirada no balcão pula "Em Rota").

---

## Equipe

| Integrante |
|------------|
| Lucas Neves Fregnani |
| Gustavo Dias Medeiros |
| Murilo Rezende Vieira |
| Jefferson Melo Lima |
| Guilherme Souza de Carvalho |
| Thiago Vaz Pinto |

- **Professor de ES II:** Prof. Marlon Palata Fanger Rodrigues
- **Orientador do PI:** Prof. Sergio Furgeri

---

## Estrutura do repositório

```
CoreERP_PI/
├── README.md
├── Entrega Completa - Engenharia de Software 2/   ← ENTREGA FINAL (ES II + BD)
│   ├── CoreERP_G02_Entrega_Final_ESII_BD.pdf      ← documento entregue
│   ├── CoreERP_G02_Entrega_Final_ESII_BD.docx     ← mesmo documento em Word
│   ├── LEIAME.md                                  ← estrutura e mapa das correções da Parcial
│   ├── diagramas/        ← fontes (.bpmn, .drawio) e imagens de todos os diagramas do documento
│   ├── planilhas/        ← matriz de rastreabilidade e registro dos pedidos de mudança
│   └── testes-bdd/       ← casos de teste em Gherkin (.feature)
└── docs/
    ├── guia/             ← guia do PI e modelo da Entrega Final (ES II + BD)
    ├── escopo/           ← escopo do projeto + versoes-anteriores/
    ├── requisitos/       ← entrevista com a revisão do professor + versoes-anteriores/
    └── atividades/       ← atividades de aula
        ├── enunciados/   ← o que o professor passou
        └── entregas/     ← o que o grupo entregou, uma pasta por atividade (AAAA-MM-DD-nome)
```

### Documentos de referência

| Documento | Situação | Observação |
|-----------|----------|------------|
| `Entrega Completa - Engenharia de Software 2/CoreERP_G02_Entrega_Final_ESII_BD.pdf` | **Vigente** | Referência dos requisitos a partir de 18/11/2026 (baseline v1.2, decisões do piloto e correção da Parcial). |
| [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf) | Referência | Escopo, riscos e protótipos das telas, na baseline v1.0. A versão editável, já com a v1.2, fica no Google Docs do grupo. |
| `docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf` | Referência | Resumo da entrevista de 01/10/2026 e revisão do professor (numeração antiga dos requisitos). |
| `docs/escopo/versoes-anteriores/` e `docs/requisitos/versoes-anteriores/` | Anteriores | Guardadas de propósito: são a evidência do histórico de versões (seção 5.3 da Entrega Final). |

O banco de dados (modelagem e scripts SQL) fica na branch `DataBase`.

### Atividades de aula

| Atividade | Data | Onde entrou na Entrega Final |
|-----------|------|------------------------------|
| [Oficina · diagramas de atividades](docs/atividades/entregas/2026-10-21-diagramas-atividades/) | 21/10/2026 | Seção 4.2 (Registrar pedido e Concluir pedido) |
| [Sequência + matriz de rastreabilidade](docs/atividades/entregas/2026-10-28-sequencia-matriz/) | 27-28/10/2026 | Seções 4.3 e 5.1 |
| [Gerenciamento de requisitos · parte 2](docs/atividades/entregas/2026-11-04-gerenciamento-requisitos-parte2/) | 04/11/2026 | Seção 5.3 (baselines e pedidos de mudança) |

---

## Como abrir os arquivos

| Extensão | Ferramenta |
|----------|------------|
| `.drawio` | [draw.io / diagrams.net](https://app.diagrams.net) (web ou desktop) |
| `.bpmn` | [bpmn.io](https://demo.bpmn.io) ou Camunda Modeler |
| `.feature` | Qualquer editor de texto (Gherkin; executável com Cucumber) |
| `.pdf` / `.docx` / `.xlsx` | Leitor de PDF, Word / LibreOffice, Excel / LibreOffice Calc |

---

## Prazos

| Marco | Quando | Situação |
|-------|--------|----------|
| Kickoff | Semana 1 · 04-05/08 | ✅ Grupo formado e empresa identificada |
| Parcial | Semana 11 · 13-14/10 | ✅ Entregue; correção aplicada na Final |
| Entrega Final | Semana 16 · 17-18/11 | ✅ Documento único de ES II + BD |
| Apresentação | Semana 17 · 23-27/11 | Evento institucional da FATEC |

---

## Fluxo de trabalho (Git)

- `main`: apenas a versão final aprovada pelo grupo.
- `develop`: integração.
- `ES2`: material da disciplina de Engenharia de Software II (esta branch).
- `DataBase`: material da disciplina de Banco de Dados.

Versões antigas que saíram desta branch (entrega Parcial em `docs/entregas/`, `CHECKLIST.md`, rascunhos e WBS em `diagramas/`) continuam no histórico do Git. Exemplo: `git show 0fb6e26:CHECKLIST.md`.
