# Dupla 1 — Frente de Loja e Comercial

**Integrantes:** Lucas Neves Fregnani e Murilo Rezende Vieira
**Branch:** `develop_LNF`
**Entrega final do PI:** 23/11/2026, com apresentação de 23 a 27/11 ("concentrada no software rodando")

> **Fontes:**
> - `docs/guia/PI_3_Sem_2026_2.docx`: orientação do PI (seção de POO, Prof. Sérgio Furgeri)
> - Branch `ES2`: `docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf` (escopo vigente: RF, RN e telas) e `docs/entregas/06-priorizacao/` (MoSCoW)

---

## 1. Divisão do grupo

Aprovada em 29/10/2026 com o responsável de POO. Cada dupla trabalha na própria branch e integra na `develop`.

| Dupla | Tema | Módulos do MVP | Melhoria / se der tempo |
| :--- | :--- | :--- | :--- |
| **1 · Lucas e Murilo** | Frente de loja e comercial | **M04** Clientes · **M05** Pedidos · **M06** Pagamentos | M07 Logística |
| 2 · Jefferson e Gustavo | Produção e suprimentos | M03 Insumos, produtos, ficha técnica, baixa de estoque · Fornecedores | M11 Compras guiadas · RF19 CSV |
| 3 · Guilherme e Thiago | Gestão administrativa e financeira | Base do sistema · M01 Login · M12 Parâmetros · M08 Financeiro · M02 Dashboard | M09 Fiscal · M10 RH/DP · auditoria |

---

## 2. Escopo da dupla

### M04 — Clientes e CRM (Tela 4)

| Item | O que pede |
| :--- | :--- |
| **RF11** | Guardar os dados do cliente no primeiro pedido e reconhecer o cliente recorrente, sem recadastro |
| **RN09** | Cliente recorrente identificado pelo **telefone (WhatsApp)** como chave principal (*a confirmar com o cliente*) |
| **RNF03** (LGPD) | Coletar só os dados necessários e permitir **anonimizar** o cliente a pedido |
| Tela 4 | Busca por nome, CPF/CNPJ ou telefone; lista de clientes com atalho para "Novo Pedido"; formulário com abas de **dados** e **endereços de entrega** |

> Comparar com o `Cliente` atual: hoje a chave única é o `cpfCnpj`, e ainda não há endereço de entrega.

### M05 — Pedidos, agenda e cozinha (Tela 5)

| Item | O que pede |
| :--- | :--- |
| **RF01** | Registrar pedidos de **balcão** e de **encomenda**, com cliente, itens, personalizações e data de entrega ou retirada |
| Fluxo de status (5.5) | **Aguardando Pagamento/Aprovação → Em Produção → Pronto → Em Rota → Concluído**; **Cancelado** a qualquer momento; retirada no balcão pula "Em Rota" |
| **RN03** | Ao passar para **Em Produção**, o estoque é baixado (chamando a Dupla 2) |
| **RN10** | Se faltar insumo, o sistema **alerta e pede confirmação**, sem bloquear |
| **RN07** | Personalização: remover ingrediente não muda o preço; adicionar tem preço definido pelo comerciante; a baixa considera a personalização |
| **RN08** | Cancelar antes de "Em Produção" não mexe no estoque; depois disso, exige registrar a perda |
| **RF12** | Agenda: pedidos por data e hora de entrega/retirada, visão por dia, capacidade diária |
| **RF10** | Comanda para a cozinha com itens, personalizações e restrições alimentares. **No MVP, em tela ou PDF** (contingência prevista no risco R02) |
| **RNF06** | Registrar pedido e mudar status em **até 3 telas** |

### M06 — Pagamentos e taxas (resumo financeiro da Tela 5)

| Item | O que pede |
| :--- | :--- |
| **RF06 / RN11** | Registrar cada pagamento recebido fora do sistema (forma, valor, data) e deduzir a **taxa da maquininha** de cada forma de pagamento |
| **RF07 / RN02** | Grande encomenda só vai para a cozinha com **sinal mínimo** registrado (50% no piloto; o percentual e o critério vêm do M12, da Dupla 3) |
| **RN04** | **Saldo devedor = total do pedido − pagamentos.** Só passa a "Concluído" com saldo zero ou com exceção registrada por um Administrativo |
| **RN05** | Lucro líquido do pedido = receita − taxas − custo da ficha técnica − custo de entrega − imposto estimado (*fórmula a confirmar*) |
| **RNF04** | **Nunca** guardar dados de cartão |

### M07 — Logística e entregas (melhoria)

RF08: entregador, custo de deslocamento. Fica para o projeto escrito, seção "Oportunidades de melhoria". O status **Em Rota** continua existindo no M05.

---

## 3. Contratos com as outras duplas

São os pontos onde o código de uma dupla usa o da outra. **Combinar nomes e assinaturas na Onda 0**, mesmo antes de implementar.

| Precisamos de | Quem entrega | Para quê |
| :--- | :--- | :--- |
| Classe `Produto` (e o DAO) | Dupla 2 | Escolher os itens do pedido |
| Ficha técnica e um método de baixa de estoque por pedido, com retorno de "estoque insuficiente" | Dupla 2 | RN03 e RN10, quando o pedido entra em "Em Produção" |
| Classe de conexão com o banco | Dupla 3 | Os DAOs da dupla |
| Usuário logado e o papel dele | Dupla 3 | Exceção de saldo só para Administrativo (RN04) |
| Parâmetros: % de sinal e critério de grande encomenda | Dupla 3 | RN02 |

| Entregamos | Para quem | Para quê |
| :--- | :--- | :--- |
| `Cliente` (e o DAO) | Dupla 3 | Contas a receber e dashboard |
| `Pedido` e `Pagamento` (e os DAOs) | Duplas 2 e 3 | Compras guiadas (pedidos futuros), contas a receber, faturamento e lucro no dashboard |

---

## 4. Decisões pendentes

**Do grupo inteiro** (travam todos os módulos):
- [ ] Interface gráfica: Swing ou JavaFX
- [ ] Acesso pela rede: Hibernate direto no banco do servidor, ou API REST (premissa 1.4 do escopo)
- [ ] Banco: o mesmo da matéria de BD (MySQL ou PostgreSQL)
- [ ] Padrão de pacotes: um pacote por módulo, igual ao `org.example.client`. Decidir também se o DAO fica em `modulo/model/dao` (como hoje) ou em `modulo/dao`

**Só da dupla:**
- [ ] Nomes dos pacotes de pedido e pagamento (o cliente está em inglês, `client`; manter um idioma só)
- [ ] O que fazer com o `ClienteEmMemoriaDAO` (não compila). Com o Hibernate, provavelmente vira um DAO com JPA
- [ ] Divisão interna. Sugestão: **Murilo** termina o M04 e depois faz o M06; **Lucas** faz o M05. Os dois juntos na integração pedido ↔ pagamento

---

## 5. Ondas até 23/11

### Onda 0 — Combinar (até 04/11)
- [ ] Decisões da seção 4
- [ ] Contratos da seção 3 combinados com as Duplas 2 e 3
- [ ] Atributos e tipos das classes do pedido e do pagamento definidos (o `enum` do status vem do item 5.5)

### Onda 1 — Cliente e pedido (05/11 a 11/11)
- [ ] M04 completo: model, DAO no banco, service com as validações e a Tela 4
- [ ] M05: criar pedido com cliente, itens e data; trocar de status seguindo o fluxo; Tela 5

### Onda 2 — Pagamento e integração (12/11 a 17/11)
- [ ] M06: registrar pagamento, taxa por forma, sinal (RN02) e saldo devedor (RN04)
- [ ] Ligar "Em Produção" à baixa de estoque da Dupla 2 (RN03 e RN10)
- [ ] Cancelamento (RN08)
- [ ] Agenda por dia (RF12)
- [ ] Comanda em tela ou PDF (RF10)
- [ ] Integrar com a `develop` e testar o fluxo inteiro com as outras duplas

### Onda 3 — Fechamento (18/11 a 23/11)
- [ ] Só correções, nenhuma funcionalidade nova
- [ ] Javadoc em todas as classes públicas da dupla
- [ ] Prints das Telas 4 e 5 para o manual do usuário (seção III do projeto escrito)
- [ ] Parte da dupla no relatório de conceitos de OO (encapsulamento, `enum`, interfaces dos DAO, exceções...) com exemplos do nosso código
- [ ] Oportunidades de melhoria da dupla: M07 Logística, impressão térmica real (ESC/POS), e o que mais não der tempo
