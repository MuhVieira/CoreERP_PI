# CoreERP — PI de Engenharia de Software II

Repositório da disciplina de **Engenharia de Software II** referente ao **Projeto Interdisciplinar (PI)** do 3º semestre de Análise e Desenvolvimento de Sistemas da **FATEC Indaiatuba "Dr. Archimedes Lammoglia"**.

> Em ES II é avaliado **apenas o Capítulo II** do documento do PI (modelagem e requisitos). Introdução, fundamentação teórica e trabalhos relacionados não entram na nota.
>
> 👉 Para acompanhar o que falta entregar, veja o **[CHECKLIST.md](CHECKLIST.md)**.

---

## Sobre o projeto

O **CoreERP** é uma plataforma de gestão empresarial (ERP desktop de retaguarda) para pequenos comércios do ramo alimentício que vendem ao consumidor final. Roda **localmente**, na rede do próprio comércio, sem hospedagem externa.

**Cliente piloto:** Sabor e Magia — confeitaria em que hoje os pedidos chegam por WhatsApp e são anotados em caderno, o estoque é controlado "de cabeça" e o cardápio é distribuído em PDF.

**Diferenciais:**

| ID | Diferencial | Resumo |
|----|-------------|--------|
| D1 | Compras guiadas por pedidos futuros | Cruza pedidos agendados × fichas técnicas × estoque e gera lista de compras com data-limite e alerta de ruptura. |
| D2 | Motor de regras configurável | Percentual de sinal, critério de "grande encomenda", gatilho de baixa de estoque e permissões ajustáveis sem alterar código. |
| D3 | Margem real por pedido | Insumos + embalagem + taxas da maquininha + custo de entrega + imposto estimado. |
| D4 | Personalização que chega à cozinha | Adicionar/remover ingrediente ajusta preço, estoque e comanda impressa juntos. |

**Números do levantamento atual** (seção 5 do [escopo vigente](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf)): 21 RF · 8 RNF · 11 RN · 5 restrições.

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
├── README.md                       ← você está aqui
├── CHECKLIST.md                    ← checklist de entrega do Capítulo II (itens 1 a 11)
├── docs/
│   ├── guia/
│   │   └── PI_Guia_Completo_Entrega_ES2_v_final.pdf    ← guia oficial do professor
│   ├── escopo/
│   │   ├── Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf   ← versão vigente (escopo + requisitos)
│   │   └── versoes-anteriores/     ← versões antigas do escopo
│   ├── requisitos/
│   │   ├── Requisitos_CoreERP-RevisaoMarlon.pdf       ← entrevista + revisão do professor (numeração antiga)
│   │   └── versoes-anteriores/
│   ├── atividades/                 ← atividades avulsas de aula (fora do Capítulo II)
│   │   ├── enunciados/             ← PDFs/guias recebidos do professor
│   │   └── entregas/               ← o que o grupo entrega, uma pasta por atividade (AAAA-MM-DD-nome)
│   │       ├── 2026-10-21-diagramas-atividades/          ← oficina · diagramas de atividades (UC27 e UC33)
│   │       ├── 2026-10-28-sequencia-matriz/              ← diagramas de sequência + matriz de rastreabilidade
│   │       └── 2026-11-04-gerenciamento-requisitos-parte2/  ← baseline, pedidos de mudança e impacto
│   └── entregas/                   ← TUDO o que vai para o professor, uma pasta por item
│       ├── 01-bpmn/                ← item 1 · BPMN AS-IS (.bpmn + .svg)
│       ├── 02-stakeholders/        ← item 2 · Levantamento de stakeholders (.pdf + .docx)
│       ├── 03-casos-de-uso/        ← item 3 · Casos de uso (.drawio + png/ com uma imagem por página)
│       ├── 05-matriz-poder/        ← item 5 · Matriz Expectativa × Poder (.pdf + .docx)
│       └── 06-priorizacao/         ← item 6 · Priorização MoSCoW + Valor × Esforço (.pdf + .docx)
└── diagramas/                      ← diagramas ainda em elaboração
    ├── 03-casos-de-uso/
    │   └── rascunhos/              ← versões anteriores dos casos de uso
    ├── 08-sequencia/               ← item 8 · Diagrama de sequência
    ├── 09-atividades/              ← item 9 · Diagrama de atividades
    ├── extra-classes/              ← diagrama de classes (pedido do Prof. Marlon, matéria do Prof. Furgeri)
    └── wbs/                        ← EAP / WBS do projeto
```

As atividades de aula não são entregas do Capítulo II, mas o conteúdo delas serve de base para os itens da Final:

| Atividade | Data | Base para |
|-----------|------|-----------|
| [Oficina · diagramas de atividades](docs/atividades/entregas/2026-10-21-diagramas-atividades/) | 21/10/2026 | Item 9 (Registrar pedido e Concluir pedido) |
| [Sequência + matriz de rastreabilidade](docs/atividades/entregas/2026-10-28-sequencia-matriz/) | 27-28/10/2026 | Itens 8 e 10 (mesmos dois casos de uso, com casos de teste) |
| [Gerenciamento de requisitos · parte 2](docs/atividades/entregas/2026-11-04-gerenciamento-requisitos-parte2/) | 04/11/2026 | Item 7 (baseline v1.0 → v1.1 e pedidos de mudança) |

O prefixo numérico das pastas (em `diagramas/` e em `docs/entregas/`) corresponde ao número do item no guia de entrega. Quando um item fica pronto, os arquivos dele saem de `diagramas/` e vão para `docs/entregas/NN-nome/`, que é a única pasta a exportar e postar no ambiente de tarefas.

### Versões dos documentos

| Documento | Situação | Observação |
|-----------|----------|------------|
| [`docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`](docs/escopo/Grupo%2002%20-%20Escopo%20e%20Prototipagem%20Sabor%20E%20Magia.pdf) | **Vigente** | Escopo completo, requisitos (21 RF, 8 RNF, 11 RN, 5 restrições, com ordem de desenvolvimento), riscos, stakeholders alinhados com a entrevista e protótipos das 8 telas. **É a referência para todos os itens.** |
| `docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf` | Referência | Resumo da entrevista (01/10/2026) e revisão do professor. A tabela de requisitos deste arquivo usa a numeração antiga (18 RF, 9 RNF); vale a do escopo vigente. |
| `docs/escopo/versoes-anteriores/Grupo02_Escopo_e_Prototipagem_Sabor_e_Magia.pdf` | Anterior | Versão anterior do escopo do Grupo 02 (18 RF, RF01 catálogo digital, papéis dos stakeholders diferentes da entrevista). |
| `docs/escopo/versoes-anteriores/Escopo_Correto.pdf` | Anterior | Versão intermediária do escopo do grupo. |
| `docs/escopo/versoes-anteriores/CoreERP_Escopo-ATUALIZADO.pdf` e `.docx` | Anterior | Versão B2C com catálogo web, gateway e HTTPS (antes da decisão por execução local). |
| `docs/requisitos/versoes-anteriores/Requisitos.pdf` | Anterior | Lista de requisitos antes da revisão. |

As versões anteriores ficam guardadas de propósito: elas servem de evidência para o **item 7 — Gerenciamento de Requisitos**.

---

## Como abrir os arquivos

| Extensão | Ferramenta |
|----------|------------|
| `.drawio` | [draw.io / diagrams.net](https://app.diagrams.net) (web ou desktop) |
| `.bpmn` | [bpmn.io](https://demo.bpmn.io) ou Camunda Modeler |
| `.gaphor` | [Gaphor](https://gaphor.org) |
| `.pdf` / `.docx` | Qualquer leitor de PDF / Word / LibreOffice |

---

## Prazos

| Marco | Quando | Conteúdo |
|-------|--------|----------|
| 1ª · Kickoff | Semana 1 · 04-05/08 | Grupo formado e empresa real identificada. |
| 2ª · Parcial | Semana 11 · 13-14/10 | Itens 1 a 6 em documento único. |
| 3ª · Entrega Final | **Semana 16 · 17-18/11** | Capítulo II completo (itens 1 a 11), pronto para apresentar. |
| Apresentação | Semana 17 · 23-27/11 | Evento institucional da FATEC. |

---

## Fluxo de trabalho (Git)

- `main` — apenas a versão final aprovada pelo grupo.
- `develop` — integração.
- `ES2` — material da disciplina de Engenharia de Software II (esta branch).

Ao adicionar um diagrama ou documento, coloque-o na pasta do item correspondente (`docs/entregas/` se estiver pronto, `diagramas/` se ainda estiver em elaboração) e marque o progresso no [CHECKLIST.md](CHECKLIST.md) no mesmo commit.
