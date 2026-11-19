# Entrega Final · Engenharia de Software II + Banco de Dados · Grupo 02 (CoreERP)

Entrega Final de 18/11/2026, montada no modelo `docs/guia/Modelo_Entrega_Final_PI_3sem_ESII_BD_ABNT.docx` e com a correção da entrega Parcial aplicada. **O arquivo principal é o PDF.**

| Arquivo | O que é |
|---------|---------|
| `CoreERP_G02_Entrega_Final_ESII_BD.pdf` | Documento único (66 páginas): seções 1 a 7, Referências e Apêndices A a D |
| `CoreERP_G02_Entrega_Final_ESII_BD.docx` | O mesmo documento em Word |
| `planilhas/` | Registro dos pedidos de mudança (PI-PM-01 a 03) e matriz de rastreabilidade com filtros |
| `testes-bdd/casos_de_teste.feature` | Os 22 casos de teste como cenários BDD em Gherkin (mesmo texto da seção 5.2) |
| `diagramas/` | Fontes editáveis (.bpmn, .drawio) e imagens de todos os diagramas |

## Estrutura do documento

| Seção | Conteúdo | Página |
|-------|----------|--------|
| 1 Introdução | Empresa (MEI familiar), problema, objetivos e justificativa | 4 |
| 2 Modelagem do negócio | BPMN AS-IS + Quadro 1 (dores → requisitos); 8 stakeholders da Sabor e Magia + matriz poder × interesse | 7 |
| 3 Requisitos | Escopo, RF01–RF21 com MoSCoW, RNF01–RNF09, RN01–RN14, R01–R05, priorização + matriz valor × esforço | 11 |
| 4 Modelagem UML | Casos de uso (visão geral), 3 diagramas de atividades, 3 diagramas de sequência | 19 |
| 5 Rastreabilidade | Matriz RF/RN/UC/atividades/sequência/teste, CT01–CT22 em Gherkin (BDD), mudanças (v1.0 → v1.1 → v1.2) | 27 |
| 6 Banco de dados | Conceitual e lógico (figuras do brModelo da branch DataBase), normalização 3FN, físico PostgreSQL 17, 10 consultas | 34 |
| 7 Considerações finais | | 40 |
| Apêndices | A: DDL · B: INSERTs e consultas · C: casos de uso por módulo · D: diagrama de classes (modelo atual; pode mudar com o back-end Java) | 42 |

## Onde cada correção da Parcial entrou

| Correção do professor | O que foi feito | Página |
|-----------------------|-----------------|--------|
| Requisitos não vieram; arquivos separados | Documento único, com requisitos, UML, rastreabilidade e banco | seção 3, p. 11 |
| 7 dores marcadas "(inferida)" | Confirmadas com José e Leonor em 18/11: 4 ficaram (José: estoque e o que produzir; Leonor: endereço do cliente recorrente, sinal e saldo de memória com calote, data e valor dos pagamentos). 3 saíram (status, repetir dados, cobrança do motoboy). Cliente final e entregadores ficaram só com o interesse | p. 4 e 9 |
| Contador com anotação no campo "Função" | Contador retirado: a loja é MEI e não tem contador | p. 9 |
| Regime tributário e vínculo dos entregadores "não informado" | MEI; motoboys terceiros autônomos, pagos por entrega ou diária | p. 4 e 9 |
| Super Admin "(equipe do projeto)" fora dos stakeholders | Super Admin = Lucas, que acumula Administrativo e Super Admin (também no diagrama de casos de uso e na RN01) | p. 8 |

## Banco de dados

A seção 6 e os Apêndices A e B usam o material da branch `DataBase` como está (commit `d3a9f96`): as figuras do modelo conceitual e do lógico (brModelo), o `01_schema.sql`, o `03_dados.sql` e o `04_consultas.sql`. Por decisão do grupo com o professor (18/11/2026), o banco fica como está, sem as alterações levantadas no PI-PM-03.

## Ainda a confirmar com o cliente

RN05 (fórmula do lucro), RN08 (devolução do sinal), RN09 (telefone como chave) e RN10 (alerta sem bloqueio). O documento diz que elas serão confirmadas durante o piloto.
