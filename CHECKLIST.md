# Checklist de entrega — Capítulo II (ES II)

Baseado em [`docs/guia/PI_Guia_Completo_Entrega_ES2_v_final.pdf`](docs/guia/PI_Guia_Completo_Entrega_ES2_v_final.pdf).
Marque `[x]` conforme for concluindo (o GitHub mostra o progresso das caixas).

> **Atenção:** no guia, o ✅ da coluna "Status" indica que a **aula** daquele item já aconteceu, não que o grupo já entregou.
> O "Diagnóstico" de cada item abaixo foi feito a partir do que existe neste repositório em **24/10/2026**.

## Resumo

| # | Item | Aula | Entrega | Situação no repositório |
|---|------|------|---------|-------------------------|
| 1 | Modelagem de Negócio (BPMN) | Sem. 2 | Parcial | ⚠️ Existe BPMN, mas é TO-BE (falta o AS-IS) |
| 2 | Stakeholders e necessidades | Sem. 3 | Parcial | ⚠️ Quadro existe; faltam necessidades e há inconsistências |
| 3 | Diagrama de Casos de Uso | Sem. 4 | Parcial | ⚠️ Cobre 3 módulos de ~10 |
| 4 | Requisitos (RF, RNF, RN, Restrições) | Sem. 5 | Parcial | ✅ Atende ao mínimo; ajustes pontuais |
| 5 | Matriz de Poder × Interesse | Sem. 6 Ter | Parcial | ❌ Não encontrado |
| 6 | Priorização (MoSCoW + Valor-Esforço) | Sem. 6 Qua | Parcial | ❌ Não encontrado |
| 7 | Gerenciamento de Requisitos | Sem. 12 · 20-21/10 | Final | ❌ Não iniciado (material já existe) |
| 8 | Diagrama de Sequência (UML) | Sem. 13 · 27-28/10 | Final | ❌ Não iniciado |
| 9 | Diagrama de Atividades (UML) | Sem. 14 · 03-04/11 | Final | ❌ Não iniciado |
| 10 | Matriz de Rastreabilidade | Sem. 15 Ter · 10/11 | Final | ❌ Não iniciado |
| 11 | Definição do Sistema a partir dos Requisitos | Sem. 15 Qua · 11/11 | Final | ⚠️ Base pronta (seção 1.3 do escopo) |
| — | Diagrama de Classes (extra) | — | Final | ❌ Não iniciado |

**Entrega Final: Semana 16 · 17-18/11/2026** — precisa estar pronta para apresentar, não é rascunho.

---

## Parte 1 — Itens da Parcial (1 a 6), revisar para a Final

### 1. Modelagem de Negócio (BPMN) — processo AS-IS

Arquivo atual: [`diagramas/01-bpmn/sabor_e_magia_pedido.bpmn`](diagramas/01-bpmn/sabor_e_magia_pedido.bpmn)

**Diagnóstico:** o BPMN atual descreve o processo **com o CoreERP** (tarefas como "Baixar estoque pela ficha técnica", "Incluir na lista de compras (D1)", "Grande encomenda? (regra D2)", "Emitir NF-e/NFC-e"). Isso é um modelo **TO-BE**. O guia pede o **AS-IS**, ou seja, como a loja funciona **hoje**.

- [ ] Modelar o processo AS-IS da Sabor e Magia (pedido por WhatsApp/Instagram → anotação no caderno → produção → entrega/retirada → pagamento), com base na entrevista de 01/10/2026
- [ ] Raias com os papéis reais: Cliente, Atendimento (Leonor), Produção/Estoque (José), Administrativo (Lucas), Entrega
- [ ] Evidenciar as dores no diagrama (anotações): estoque "de cabeça", cardápio em PDF, personalização que se perde, entrega sem controle de custo
- [ ] Manter o BPMN atual como **TO-BE** (renomear para `sabor_e_magia_pedido_TO-BE.bpmn`); é um bom complemento para comparar antes × depois
- [ ] Exportar os diagramas em PNG/SVG para colocar no documento

### 2. Levantamento de stakeholders e necessidades

Fonte atual: Quadro 1, seção 7 de [`docs/escopo/Grupo02_Escopo_e_Prototipagem_Sabor_e_Magia.pdf`](docs/escopo/Grupo02_Escopo_e_Prototipagem_Sabor_e_Magia.pdf)

**Diagnóstico:** o quadro lista descrição e responsabilidades, mas não traz as **necessidades na linguagem do stakeholder**, que é o que o guia pede. Além disso, os papéis não batem com a entrevista:

| Fonte | Lucas | José | Leonor | Matheus |
|-------|-------|------|--------|---------|
| Entrevista (Requisitos_RevisaoMarlon) | Administrativo, dono/decisor | Banco, estoque e produção | Atendimento WhatsApp/Instagram | — |
| Quadro 1 (Escopo Grupo 02) | Contador | Funcionário | Gestora/Proprietária | Administrador do sistema |

- [ ] Resolver a inconsistência de papéis (confirmar com o cliente quem é quem) e alinhar com o item 5
- [ ] Adicionar a coluna **"Necessidade (na linguagem dele)"**, usando falas da entrevista. Ex.: Lucas: *"Recebo pedidos por WhatsApp e anoto em meu caderno… não tenho controle de estoque, vai tudo de cabeça"*
- [ ] Nomear os "Usuários operacionais" ou fundir com as linhas de José e Leonor
- [ ] Avaliar incluir **Fornecedores** (estavam na versão anterior e são afetados por contas a pagar e pelo D1) e **Clientes finais** (sofrem com o cardápio em PDF)

### 3. Diagrama de Casos de Uso

Arquivo atual: [`diagramas/03-casos-de-uso/Diagrama_CasosDeUso.drawio`](diagramas/03-casos-de-uso/Diagrama_CasosDeUso.drawio)
Rascunhos: [`rascunhos/CasosDeUso_por_modulo.drawio`](diagramas/03-casos-de-uso/rascunhos/CasosDeUso_por_modulo.drawio) (7 módulos) e [`rascunhos/Novo_Modelo.gaphor`](diagramas/03-casos-de-uso/rascunhos/Novo_Modelo.gaphor)

**Diagnóstico:** o diagrama principal tem páginas para **Pedidos**, **Estoque** e **Administração** (+ uma "Página-4" vazia), com `<<include>>` e `<<extend>>`. Faltam os módulos de Financeiro, Pagamentos, Logística, Fiscal/Contábil, RH/DP, Relatórios/Dashboards e Compras guiadas (D1).

- [ ] Cobrir todos os módulos (M01 a M12 do escopo); usar o rascunho por módulo como ponto de partida
- [ ] Remover o caso **"Calculo de rota"**: roteirização automática está **fora do escopo** (seção 1.3)
- [ ] No Gaphor, o ator **"Gateway Pagamento"** contradiz o escopo (pagamento online está fora desta versão); remover ou marcar como futuro
- [ ] Revisar o ator **"Cliente"**: nesta versão quem registra o pedido é o operador (catálogo web é melhoria futura)
- [ ] Padronizar os nomes dos atores com o item 2 (Proprietário, Operacional, Administrativo, Super Admin, conforme RN01)
- [ ] Apagar a "Página-4" vazia
- [ ] Decidir qual versão é a oficial e mover as outras para `rascunhos/`
- [ ] Exportar PNG/SVG de cada página para o documento

### 4. Requisitos (RF, RNF, RN, Restrições)

Fonte vigente: [`docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf`](docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf)

**Mínimo do guia:** 5+ RF · 3+ RNF · 2+ RN · 1+ Restrição.

- [x] RF: 18 (RF01 a RF18)
- [x] RNF: 9 (RNF01, 02, 04, 05, 06, 08, 09, 10, 11)
- [x] RN: 11 (RN01 a RN11)
- [x] Restrições: 5 (Prazo, Escopo, Infraestrutura, Restrição tripla, Qualidade)
- [ ] **RF01 (Catálogo digital)** está na lista, mas o catálogo está fora do escopo desta versão: marcar como "Futuro" ou retirar (e registrar no item 7)
- [ ] Numeração de RNF com lacunas (faltam RNF03 e RNF07): explicar no item 7 ou renumerar
- [ ] Tornar os RNF mensuráveis onde der (ex.: tempo de resposta, RPO/RTO do backup; a versão anterior tinha "perda máxima de 24 h e retorno em até 4 h")
- [ ] Confirmar com o cliente as regras marcadas "a confirmar" (RN05, RN08, RN09, RN10)

### 5. Matriz de Poder × Interesse

**Diagnóstico:** não foi encontrada em nenhum documento do repositório. A versão anterior do escopo tinha só uma coluna "Influência" (Alta/Média/Baixa), o que não é suficiente.

- [ ] Montar a matriz 2×2 com os quatro quadrantes: **Gerenciar de perto** (alto poder, alto interesse) · **Manter satisfeito** (alto poder, baixo interesse) · **Manter informado** (baixo poder, alto interesse) · **Monitorar** (baixo poder, baixo interesse)
- [ ] Posicionar todos os stakeholders do item 2
- [ ] Mapear as **expectativas** de cada stakeholder (o guia exige isso)
- [ ] Incluir a figura e uma tabela de apoio no documento

### 6. Priorização (MoSCoW + Valor × Esforço)

**Diagnóstico:** não encontrada.

- [ ] Classificar **todos os RF** em Must / Should / Could / Won't (sugestão: RF01 catálogo web = Won't nesta versão)
- [ ] Atribuir **Valor** e **Esforço** (ex.: escala 1 a 5) a cada RF
- [ ] Montar a matriz Valor × Esforço (Quick wins · Grandes apostas · Preenchimento · Evitar)
- [ ] Justificar em 1 linha as prioridades dos diferenciais (RF12 = D1, RF13 = D2)
- [ ] Conferir se MoSCoW e Valor × Esforço são coerentes entre si

### Documento único da Parcial

- [ ] Os 6 itens reunidos em **um único documento**
- [ ] PDF entregue salvo em `docs/entregas/` (ex.: `Entrega2_Parcial_CoreERP.pdf`)
- [ ] Feedback do professor registrado (o arquivo `Requisitos_CoreERP-RevisaoMarlon.pdf` indica que já houve uma revisão)

---

## Parte 2 — Itens novos da Final (7 a 11)

### 7. Gerenciamento de Requisitos

O repositório já tem três versões dos requisitos, que servem de histórico:

| Versão | Data | Arquivo |
|--------|------|---------|
| v1 | 01/10/2026 | `docs/escopo/versoes-anteriores/CoreERP_Escopo-ATUALIZADO.pdf` (B2C, catálogo web) |
| v2 | 03/10/2026 | `docs/requisitos/versoes-anteriores/Requisitos.pdf` |
| v3 | 10/10/2026 | `docs/requisitos/Requisitos_CoreERP-RevisaoMarlon.pdf` (desktop, execução local) |

Mudanças já identificadas entre a v1 e a v3:

- RF01 Catálogo digital → passou a ser melhoria futura
- RF05 Pagamento online por link → registro manual dos pagamentos recebidos fora do sistema
- RF08 Emissão via emissor de terceiros por API → biblioteca de código aberto
- RNF01 Plataforma híbrida/responsiva → plataforma desktop
- RNF02 Catálogo externo por proxy/IP estático → execução 100% local
- RNF03 (HTTPS) e RNF07 (desempenho do catálogo) → removidos
- Novos: RF17 (RH/DP), RF18 (Fiscal e contábil), RNF11 (atualização de regras fiscais), RN11 (registro de pagamentos)

Checklist:

- [ ] Definir o padrão de identificação e versionamento (ID, versão, status: Proposto / Aprovado / Implementado / Removido)
- [ ] Montar o **histórico de mudanças** (tabela: data, requisito, mudança, motivo, quem solicitou, quem aprovou) com as mudanças acima
- [ ] Descrever o **processo de controle de mudanças** (como uma mudança é solicitada, analisada quanto ao impacto, aprovada e comunicada)
- [ ] Indicar a ferramenta usada (este repositório Git, planilha, etc.)
- [ ] Explicar a origem de cada requisito (Entrevista × Proposta da equipe), como já era feito na v1

### 8. Diagrama de Sequência (UML)

- [ ] Escolher os fluxos (sugestão: 2 ou 3 dos mais importantes)
  - [ ] Registrar pedido com sinal: verificação de "grande encomenda" (RN02) e cálculo do saldo (RN04)
  - [ ] Pedido entra em produção: baixa de estoque pela ficha técnica (RN03), alerta de estoque insuficiente (RN10) e impressão da comanda (RF09)
  - [ ] Opcional: gerar lista de compras guiada por pedidos futuros (D1 / RF12)
- [ ] Usar lifelines coerentes com os casos de uso (ator → telas → controladores/serviços → entidades)
- [ ] Mostrar mensagens síncronas/assíncronas, retornos e fragmentos `alt`/`opt`/`loop` quando houver decisão
- [ ] Salvar a fonte em `diagramas/08-sequencia/` e exportar PNG/SVG

### 9. Diagrama de Atividades (UML)

- [ ] Modelar o fluxo do pedido com **raias (swimlanes) por responsável**: Atendimento, Cozinha/Produção, Estoque, Financeiro, Entrega (o BPMN TO-BE atual serve de base)
- [ ] Incluir decisões (grande encomenda? estoque suficiente? entrega ou retirada? cliente quer NF?), fork/join se houver paralelismo, nó inicial e final
- [ ] Coerência com o fluxo de status: Aguardando Pagamento/Aprovação → Em Produção → Pronto → Em Rota → Concluído
- [ ] Salvar em `diagramas/09-atividades/` e exportar PNG/SVG

### 10. Matriz de Rastreabilidade

- [ ] Tabela com uma linha por requisito (RF e RN, e RNF quando fizer sentido)
- [ ] Colunas: Requisito · Origem (stakeholder/entrevista) · Caso de Uso · Diagrama de Sequência · Diagrama de Atividades · Tela do protótipo · Prioridade (MoSCoW)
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
