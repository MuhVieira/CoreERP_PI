# Checklist — Dupla 3: Gestão administrativa e financeira

**Integrantes:** Guilherme Souza de Carvalho e Thiago Vaz Pinto
**Branch:** `develop_THP` (como entrar nela: veja o [README](README.md#-tutorial-rápido--clonar-o-repositório-e-entrar-na-branch-develop_thp))
**Entrega final do PI:** 23/11/2026, com apresentação de 23 a 27/11 e o software rodando nas 3 máquinas

> **Fontes deste checklist:**
> - Escopo vigente (branch `ES2`): `docs/escopo/Grupo 02 - Escopo e Prototipagem Sabor E Magia.pdf`, seções 4 (macro funções), 5.2 (RF), 5.4 (RN) e 5.5 (fluxo do pedido)
> - Divisão das duplas aprovada em 29/10/2026
> - Reunião de arquitetura de 02/11/2026: Java 25, PostgreSQL, Hibernate (JPA), RMI, Swing, nomes em português, `RegraDeNegocioException` no `shared`

---

## 1. Introdução

### 1.1 O que é o CoreERP

O CoreERP é um ERP desktop para a confeitaria **Sabor e Magia**. Ele roda na rede local da loja, sem hospedagem externa, em **3 máquinas**:

```
 Estação (client)                Host (server)                       Banco
 telas Swing + controllers  ─►   services + regras + DAOs     ─►   PostgreSQL
                            RMI  Hibernate + servidor RMI     JPA
```

- A **estação** só mostra as telas e chama o Host pela rede (RMI). Ela não tem Hibernate nem a senha do banco.
- O **Host** guarda as regras de negócio e é o único que fala com o banco.
- Pela rede só passam **DTOs** (objetos simples com os dados) e a `RegraDeNegocioException`. As entidades do Hibernate ficam no Host.

### 1.2 A divisão do grupo

| Dupla | Tema | Módulos do MVP | Melhoria / se der tempo |
| :--- | :--- | :--- | :--- |
| 1 · Lucas e Murilo | Frente de loja e comercial | M04 Clientes · M05 Pedidos · M06 Pagamentos | M07 Logística |
| 2 · Jefferson e Gustavo | Produção e suprimentos | M03 Estoque e fichas técnicas · Fornecedores | M11 Compras guiadas · RF19 CSV |
| **3 · Guilherme e Thiago** | **Gestão administrativa e financeira** | **Base técnica · M01 Acesso · M12 Parâmetros · M08 Financeiro · M02 Dashboard** | **M09 Fiscal · M10 RH/DP · RF18 Auditoria · RF15 Relatórios** |

### 1.3 Os módulos da Dupla 3

| Módulo | O que faz | Requisitos do escopo |
| :--- | :--- | :--- |
| **Base técnica** | A estrutura que todas as duplas usam: projeto Maven com `shared`/`server`/`client`, conexão com o banco, servidor RMI e janela principal | Restrições 5.1, RNF01, RNF02 |
| **M01 — Acesso e papéis** | Login e controle do que cada papel pode fazer | RF17, RN01 (RF18 auditoria fica como melhoria) |
| **M12 — Motor de regras (D2)** | Parâmetros da loja guardados no banco e alterados sem mexer no código | RF14, RN02, RN03, RN01 |
| **M08 — Financeiro** | Contas a pagar, contas a receber e fluxo de caixa | RF03, RF04, RF05 |
| **M02 — Painel gerencial** | Faturamento, lucro bruto, gastos gerais e lucro líquido do período | RF16, RN05 (RF15 relatórios fica como melhoria) |

### 1.4 Como o trabalho vai ser feito

1. **Base técnica primeiro.** As outras duplas dependem dela para rodar o sistema nas 3 máquinas, então ela vem antes de tudo.
2. **Um módulo de cada vez, da tela ao banco** (fatia vertical): entidade → DAO → service → interface remota no `shared` → controller → tela. Cada fatia só conta como pronta quando funciona a partir de outra máquina.
3. **Contratos antes do código.** Os pontos de contato com as outras duplas são **interfaces no `shared`**. Combinem os nomes e os métodos antes de implementar, porque assim cada dupla pode programar sem esperar a outra terminar.
4. **Todo o trabalho fica na `develop_THP`.** Façam commits pequenos e com frequência, registrem cada mudança no `CHANGELOG.md` e integrem com as outras duplas pelo menos uma vez por semana.

### 1.5 Como a Dupla 3 se comunica com o resto do sistema

A Dupla 3 fica no começo do sistema (login, base e parâmetros) e também no fim (financeiro e dashboard):

```
                 ┌──────────── Base técnica (Dupla 3) ────────────┐
                 │  Maven shared/server/client · Hibernate · RMI  │
                 └───────────────────────┬────────────────────────┘
                                         │ todas as duplas rodam em cima dela
 [M01] Login ── usuário e papel ─────────┼──────► todas as telas (RN01)
 [M12] Parâmetros ── % de sinal, grande encomenda ─► [M05/M06] Dupla 1 (RN02)

 [M05/M06] Pedidos e pagamentos (Dupla 1) ──► [M08] Contas a receber ─┐
 Fornecedores (Dupla 2) ────────────────────► [M08] Contas a pagar ───┼─► [M08] Fluxo de caixa ─► [M02] Dashboard
 Custo da ficha técnica (Dupla 2) ──────────────────────────────────────────────────────────────► [M02] lucro bruto
```

**O que a Dupla 3 entrega para as outras:**

| Entrega (no `shared`) | Para quem | Para quê |
| :--- | :--- | :--- |
| Estrutura Maven, `persistence.xml` e fábrica do `EntityManager` | Todas | Todo DAO usa a mesma conexão com o banco |
| Servidor RMI e janela principal com o menu | Todas | Cada dupla registra os seus services e coloca as suas telas no menu |
| `RegraDeNegocioException` | Todas | Erro de regra com uma mensagem que a tela mostra num `JOptionPane` |
| `UsuarioService` (login) + `UsuarioDTO` com o papel | Todas | Saber quem está logado e liberar as funções certas (RN01). Ex.: só o Administrativo registra exceção de saldo (RN04) |
| `ParametroService` | Dupla 1 | % de sinal e critério de grande encomenda (RN02) |

**O que a Dupla 3 recebe das outras:**

| Precisa de | Quem entrega | Para quê |
| :--- | :--- | :--- |
| `PedidoService` / `PagamentoService` (pedidos e pagamentos por período) | Dupla 1 | Gerar as contas a receber (RF04) e calcular o faturamento (RF16) |
| Lucro líquido por pedido | Dupla 1 (M06, RN05) | Somar no dashboard |
| `FornecedorService` | Dupla 2 | Contas a pagar de fornecedores (RF03) |
| Custo de insumos e embalagens pela ficha técnica | Dupla 2 | Calcular o CMV e o lucro bruto (RF16) |

---

## 2. Desenvolvimento

Marquem `[x]` conforme forem terminando. **Ordem sugerida:** fase 0 → 1 → 2 → 3 → 4 → 5 → 6. As datas acompanham o cronograma do grupo.

### Fase 0 — Preparar o ambiente (imediato)

- [ ] Clonar o repositório e entrar na `develop_THP` ([tutorial no README](README.md#-tutorial-rápido--clonar-o-repositório-e-entrar-na-branch-develop_thp))
- [ ] JDK 25 instalado e configurado no IntelliJ (`java -version` mostrando 25)
- [ ] PostgreSQL instalado na máquina que vai ser o **Banco**, com o banco `sabor_magia` criado
- [ ] Adicionar o JUnit e o Surefire no `pom.xml` (veja o [Anexo A](#anexo-a--junit-e-surefire))
- [ ] Saber que a `main` hoje **não compila**: falta o método `listartodos()` no `ClienteHibernateDAO`. O código do cliente é do Murilo e **não deve ser alterado pela dupla**. Combinar com o Lucas e o Murilo como trazer a versão atualizada, que está na branch de integração `merge_Murilo_Lucas`
- [ ] Combinar com o grupo o padrão de pacotes. Na `develop` o Murilo usa pacotes por camada (`org.example.model`, `org.example.dao`, `org.example.service`), e a reunião decidiu **nomes em português**

### Fase 1 — Base técnica (até 11/11)

**Estrutura Maven:**
- [ ] `pom.xml` pai com `<packaging>pom</packaging>` e os 3 módulos: `shared`, `server` e `client`
- [ ] Java 25 (`maven.compiler.release` 25) e as versões das dependências ficam **só no `pom.xml` pai**
- [ ] `server` depende do `shared`, e `client` também depende do `shared`. O `client` **não** depende do `server`
- [ ] Hibernate e o driver do PostgreSQL **só no `server`**
- [ ] `mvn package` gera os 3 JARs sem erro

**Banco e Hibernate (no `server`):**
- [ ] `persistence.xml` único para o sistema, dentro do `server`. Combinar com o grupo quem é o dono do arquivo, porque toda entidade nova precisa ser listada nele
- [ ] Classe fábrica do `EntityManager` (por exemplo, `JPAUtil`), com um único `EntityManagerFactory` para o sistema inteiro
- [ ] Testar o Hibernate no Java 25. O Hibernate 6.5.2 do `pom.xml` usa o Byte Buddy 1.14.15, que é anterior ao Java 25. Se aparecer erro do Byte Buddy, atualizar o Hibernate (encaminhamento da reunião de 02/11)
- [ ] O PostgreSQL aceitando conexões de outras máquinas (`listen_addresses` no `postgresql.conf` e uma linha da rede no `pg_hba.conf`)

**Comunicação RMI:**
- [ ] `RegraDeNegocioException` no `shared`
- [ ] Classe principal do Host que cria o registro RMI na porta **1099** e publica os services numa **porta fixa**
- [ ] Host iniciado com `-Djava.rmi.server.hostname=<IP do Host>`
- [ ] Portas liberadas no firewall do Host
- [ ] Teste: uma estação chama um método do Host **a partir de outra máquina**

**Janela principal (no `client`):**
- [ ] `JFrame` principal com o menu das áreas do sistema, onde cada dupla vai pendurar as suas telas
- [ ] Chamadas ao Host dentro de `SwingWorker`, para a tela não travar enquanto espera a rede
- [ ] Tratar a `RemoteException` (falha de rede) com uma mensagem amigável num `JOptionPane`

**Avisar o grupo quando a base estiver pronta**, porque as outras duplas precisam dela para integrar.

### Fase 2 — M01: Acesso e papéis (até 11/11)

RF17: autenticar os usuários e restringir o acesso conforme o papel. RN01: Operacional, Administrativo e Super Admin.

- [ ] `enum Papel` com `OPERACIONAL`, `ADMINISTRATIVO` e `SUPER_ADMIN`
- [ ] Entidade `Usuario` (`@Entity`): login, senha **guardada como hash** (nunca a senha em texto puro), nome, papel e ativo
- [ ] `UsuarioDAO` (interface) e `UsuarioHibernateDAO`, seguindo o padrão do `ClienteDAO`
- [ ] `UsuarioDTO` no `shared`, **sem a senha**
- [ ] Interface remota `UsuarioService` no `shared`, com o login devolvendo o `UsuarioDTO` (com o papel) ou lançando `RegraDeNegocioException` com "usuário ou senha inválidos"
- [ ] Implementação do service no `server`, com a transação aberta e fechada no service
- [ ] Um usuário Super Admin criado na primeira vez que o sistema roda, para dar para entrar
- [ ] Tela de login e o usuário logado guardado na estação durante a sessão
- [ ] Menu da janela principal mostrando só o que o papel pode acessar (RN01):
  - Operacional: Atendimento, Cozinha e Baixa de Estoque
  - Administrativo: operações e relatórios financeiros
  - Super Admin: acesso total
- [ ] Testes com JUnit da regra de login e das permissões de cada papel
- [ ] Combinar com as outras duplas como elas consultam o usuário logado e o papel dele

### Fase 3 — M12: Motor de regras, versão mínima (até 14/11)

RF14: o Administrativo configura, sem alterar o código, o percentual de sinal, o critério de grande encomenda, o gatilho de baixa de estoque e as permissões por papel.

- [ ] Entidade `Parametro` (tabela de parâmetros: chave, valor, descrição)
- [ ] `ParametroDAO` e `ParametroHibernateDAO`
- [ ] Parâmetros iniciais do piloto:
  - [ ] Percentual mínimo de sinal para grande encomenda: **50%** (RN02)
  - [ ] Critério de grande encomenda, por valor, quantidade ou tipo (RN02). Combinar com a Dupla 1 qual critério entra no MVP
  - [ ] Gatilho de baixa de estoque: passagem para **"Em Produção"** (RN03)
- [ ] Interface remota `ParametroService` no `shared`, com métodos para ler cada parâmetro (por exemplo, o percentual de sinal como `BigDecimal`)
- [ ] Só o Administrativo e o Super Admin podem alterar parâmetros (usa o papel do M01)
- [ ] Validações no service: percentual entre 0 e 100, valor obrigatório e mensagem clara na `RegraDeNegocioException`
- [ ] Tela simples para listar e alterar os parâmetros
- [ ] Testes com JUnit das validações
- [ ] Entregar o `ParametroService` para a Dupla 1 usar no RN02
- [ ] Permissões por papel configuráveis (RF14 e RN01): no MVP os 3 papéis ficam fixos. Deixar isso registrado como melhoria se não der tempo

### Fase 4 — M08: Financeiro (até 17/11)

**Contas a pagar (RF03):** fornecedores, pró-labore, salários e despesas gerais, com vencimento e status de pagamento.
- [ ] `enum CategoriaDespesa` (`FORNECEDOR`, `PRO_LABORE`, `SALARIO`, `DESPESA_GERAL`) e `enum StatusConta` (por exemplo, `PENDENTE`, `PAGA`, `VENCIDA`)
- [ ] Entidade `ContaPagar`: descrição, categoria, valor (`BigDecimal`), vencimento (`LocalDate`), data do pagamento, status e fornecedor (quando a categoria for `FORNECEDOR`, ligado ao `Fornecedor` da Dupla 2)
- [ ] DAO, service, DTO e interface remota
- [ ] Registrar, listar por período e marcar como paga

**Contas a receber (RF04):** geradas a partir dos pedidos e atualizadas conforme os pagamentos.
- [ ] Entidade `ContaReceber` ligada ao pedido da Dupla 1: valor total, valor recebido, saldo e status
- [ ] Combinar com a Dupla 1 **quando** a conta a receber é criada (na aprovação do pedido?) e **como** ela é atualizada a cada pagamento registrado (RN11)
- [ ] O saldo segue a mesma regra do RN04 (total − pagamentos), sem calcular de um jeito diferente do M06

**Fluxo de caixa (RF05):** entradas e saídas consolidadas por período.
- [ ] Método no service que recebe data inicial e data final e devolve as entradas (pagamentos recebidos), as saídas (contas pagas) e o saldo do período
- [ ] Tela do financeiro com as contas a pagar, as contas a receber e o fluxo de caixa
- [ ] Testes com JUnit dos cálculos (use `BigDecimal`, nunca `double`, para dinheiro)

### Fase 5 — M02: Painel gerencial (até 17/11)

RF16: exibir no painel principal o faturamento, o lucro bruto, os gastos gerais e o lucro líquido do período.

- [ ] Combinar com o grupo as fórmulas, porque o RN05 diz que a fórmula do lucro "será validada com o cliente". Proposta para começar:
  - Faturamento = soma dos pedidos do período (Dupla 1)
  - Lucro bruto = faturamento − custo dos insumos e embalagens (CMV, Dupla 2)
  - Gastos gerais = contas pagas no período (M08)
  - Lucro líquido = lucro bruto − taxas da maquininha (Dupla 1, M06) − gastos gerais
- [ ] `DashboardDTO` no `shared` com os 4 valores e o período
- [ ] Interface remota `DashboardService` com um método que recebe o período e devolve o `DashboardDTO`
- [ ] O service do dashboard só **consulta** os services das outras duplas e do M08, e não recalcula regras que são delas
- [ ] Tela do painel com filtro de período (dia, semana e mês), mostrada logo depois do login para o Administrativo
- [ ] Testes com JUnit dos cálculos, com valores conhecidos

### Fase 6 — Integração e fechamento (18/11 a 23/11)

- [ ] Integrar a `develop_THP` com as outras duplas e testar o fluxo inteiro: login → pedido → pagamento → contas a receber → dashboard
- [ ] Teste final nas 3 máquinas (Banco, Host e Estação)
- [ ] Só correções nesta fase, sem funcionalidade nova
- [ ] Javadoc em todas as classes e métodos públicos da dupla (`@param`, `@return`, `@throws`) e `mvn javadoc:javadoc` gerando sem erro
- [ ] `CHANGELOG.md` atualizado
- [ ] Prints das telas da dupla para o manual do usuário
- [ ] Parte da dupla no relatório de conceitos de OO, com exemplos do código: `enum Papel`, interfaces dos DAOs e services, encapsulamento do `Usuario` (senha sem getter público), exceções, DTO
- [ ] Parte da dupla no documento de arquitetura: diagrama de camadas e diagrama de implantação (o que roda em cada máquina)
- [ ] Oportunidades de melhoria para o projeto escrito: M09 Fiscal, M10 RH/DP, RF18 Auditoria, RF15 Relatórios e permissões configuráveis, se não entrarem

### Se sobrar tempo (melhorias)

- [ ] **RF18 — Auditoria:** registrar as ações críticas (mudança de status, cancelamento, ajuste de estoque, exceção de saldo e emissão fiscal) com usuário, data e hora. Ninguém exclui os logs (RN01)
- [ ] **M10 — RH e DP (RF20):** cadastro de colaboradores, cargos, setores e salários, sem calcular a folha
- [ ] **M09 — Fiscal e contábil (RF21):** organizar receitas e despesas por período, com estimativa de tributos. A emissão de NF-e/NFC-e (RF09) fica fora do MVP
- [ ] **RF15 — Relatórios:** vendas, CMV, margem por pedido e por produto, filtrados por período

---

## 3. Conclusão — o que é esperado da Dupla 3

Ao final, a `develop_THP` deve estar **pronta para integrar com as outras duplas**, com:

1. **Base técnica funcionando e publicada no git:** o projeto Maven `shared`/`server`/`client` compilando com `mvn package`, o Host conectado ao PostgreSQL pelo Hibernate e uma estação chamando o Host por RMI **a partir de outra máquina**. As Duplas 1 e 2 conseguem colocar os seus services e as suas telas em cima dessa base.
2. **M01 pronto e integrado com todos os módulos:** login funcionando, o usuário logado e o papel dele disponíveis para todas as telas, e o menu respeitando o RN01.
3. **M12 pronto e integrado com o M05/M06 da Dupla 1:** o `ParametroService` entregando o percentual de sinal e o critério de grande encomenda, e o Administrativo alterando os parâmetros sem mexer no código (RF14).
4. **M08 pronto e integrado com o M05/M06 (Dupla 1) e com os fornecedores (Dupla 2):** contas a receber geradas a partir dos pedidos e atualizadas pelos pagamentos, contas a pagar registradas e fluxo de caixa por período.
5. **M02 pronto e integrado com o M08 e com as Duplas 1 e 2:** o painel mostrando o faturamento, o lucro bruto, os gastos gerais e o lucro líquido do período, com as fórmulas combinadas com o grupo.
6. **Qualidade:** `mvn test` passando, Javadoc gerado, `CHANGELOG.md` em dia e nenhum arquivo do `client` importando DAO ou `jakarta.persistence`.

**Pronto quando:** na apresentação, um Administrativo faz login numa estação, vê no dashboard os números de um pedido que outra estação acabou de registrar e pagar, e altera o percentual de sinal sem ninguém abrir o código.

---

## Anexo A — JUnit e Surefire

### Por que usar

- **JUnit** é a biblioteca de **testes automatizados** do Java. Cada teste é um método que roda um pedaço do código e confere se o resultado é o esperado. Para a Dupla 3 ele é essencial, porque os módulos são cheios de regras e cálculos com dinheiro (sinal, saldo, fluxo de caixa, lucro) que precisam dar o valor certo sempre. Também ajuda a mostrar, no relatório de POO, que as regras foram verificadas.
- **Surefire** é o plugin do Maven que **encontra e executa os testes** quando vocês rodam `mvn test` ou `mvn package`. Sem ele declarado com uma versão nova, o Maven pode usar uma versão antiga do plugin, e os testes do JUnit não rodam ou nem são encontrados.

### Versões

| Ferramenta | Versão | Observação |
| :--- | :--- | :--- |
| JUnit (`org.junit.jupiter:junit-jupiter`) | **6.1.3** | Precisa do Java 17 ou mais novo, então funciona no Java 25 |
| Maven Surefire (`org.apache.maven.plugins:maven-surefire-plugin`) | **3.6.1** | Mesmas versões usadas e testadas na branch `develop_LNF` |

As duas foram testadas com o Java 25 e o Maven 3.9.12, com `mvn test` passando.

### Como colocar no projeto

**1.** No `pom.xml`, dentro de `<dependencies>`, adicionem o JUnit. O `scope` `test` faz com que ele só seja usado nos testes e não vá para o JAR final:

```xml
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>6.1.3</version>
    <scope>test</scope>
</dependency>
```

**2.** No `pom.xml`, dentro de `<build><plugins>`, adicionem o Surefire:

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.6.1</version>
</plugin>
```

> Quando o projeto virar multi-módulo (fase 1), coloquem as versões no `pom.xml` pai (em `<dependencyManagement>` e `<pluginManagement>`) e a dependência do JUnit nos módulos que tiverem testes, normalmente o `server`.

**3.** No IntelliJ, cliquem em **Reload All Maven Projects** (o ícone de setas na aba Maven), para ele baixar o JUnit.

**4.** Os testes ficam em `src/test/java`, no **mesmo pacote** da classe testada. O nome da classe de teste termina em `Test`, que é como o Surefire a encontra. Exemplo, com o cálculo do sinal do RN02:

`src/test/java/org/example/SinalTest.java`
```java
package org.example;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SinalTest {

    @Test
    void sinalDe50PorCentoDeUmPedidoDe200Reais() {
        BigDecimal total = new BigDecimal("200.00");
        BigDecimal percentual = new BigDecimal("50");

        BigDecimal sinal = total.multiply(percentual).divide(new BigDecimal("100"));

        assertEquals(new BigDecimal("100.00"), sinal);
    }
}
```

- `@Test` marca o método como um teste.
- `assertEquals(esperado, obtido)` faz o teste falhar se os dois valores forem diferentes.
- Quando o código de verdade existir, o teste chama a classe de vocês (por exemplo, o service de parâmetros) em vez de fazer a conta dentro do próprio teste.

**5.** Rodem os testes:

```bash
mvn test
```

O resultado esperado é `Tests run: 1, Failures: 0, Errors: 0` e `BUILD SUCCESS`. Enquanto o `ClienteHibernateDAO` não compilar (veja a fase 0), o `mvn test` para com erro de compilação antes de chegar nos testes. No IntelliJ também dá para rodar clicando na seta verde ao lado da classe ou do método de teste.
