# 📚 Projeto Interdisciplinar — Guia de Configuração do Repositório

Leia este guia completamente antes de começar a trabalhar no projeto.

## ⚠️ AVISO IMPORTANTE

A branch `main` é exclusiva para o projeto finalizado. 
**NÃO faça commits diretamente na `main`.** Cada membro do grupo deve criar sua própria branch com seu nome antes de começar a desenvolver qualquer funcionalidade ou alteração. Todo o desenvolvimento deve acontecer na branch individual. A `main` só receberá o código quando o projeto estiver concluído e aprovado por todos do grupo.

---

## 📋 Pré-requisitos

Antes de começar, certifique-se de ter instalado em sua máquina:
- Git
- **JDK 25** (a versão do Java combinada pelo grupo em 02/11/2026)
- **Maven 3.9** ou mais novo (o IntelliJ já traz um embutido)
- Uma IDE ou editor de código (ex: IntelliJ IDEA, VS Code)
- Conta no GitHub com acesso ao repositório do grupo

Para verificar se estão instalados, abra o terminal e execute:
```bash
git --version
java -version
mvn -v
```

O `java -version` precisa mostrar **25**. Se aparecer outra versão, instale o JDK 25 antes de continuar.

---

## 🚀 Tutorial rápido — Clonar o repositório e entrar na branch `develop_THP`

Este é o caminho mais curto para quem vai trabalhar na branch `develop_THP` (Dupla 3: Guilherme e Thiago). Os passos 1 a 6, mais abaixo, explicam cada comando com mais detalhes.

**1. Clone o repositório** (só na primeira vez):
```bash
git clone https://github.com/MuhVieira/CoreERP_PI.git
cd CoreERP_PI
```

**2. Veja as branches que existem no GitHub:**
```bash
git fetch origin
git branch -a
```
Na lista deve aparecer `remotes/origin/develop_THP`.

**3. Entre na branch `develop_THP`:**
```bash
git switch develop_THP
```
Como a branch já existe no GitHub, o Git cria a sua cópia local e já a liga com a `origin/develop_THP`. Se o seu Git for antigo e não tiver `switch`, use:
```bash
git checkout -b develop_THP origin/develop_THP
```

**4. Confira se deu certo:**
```bash
git branch
git status
```
O `git branch` deve mostrar `* develop_THP`, e o `git status` deve mostrar `Your branch is up to date with 'origin/develop_THP'`.

**5. Abra no IntelliJ:**
1. `File > Open` e escolha a pasta `CoreERP_PI` (a pasta que tem o `pom.xml`). Se o IntelliJ perguntar, abra como projeto **Maven**.
2. `File > Project Structure > Project`: em **SDK**, escolha o seu **JDK 25**, e em **Language level**, escolha **25**.
3. Se o IntelliJ mostrar "SDK not found", é só escolher o JDK 25 da sua máquina. O nome do SDK muda de um computador para outro, então **não precisa commitar** a mudança que isso causa no `.idea/misc.xml`.

**6. Antes de cada sessão de trabalho, atualize a branch:**
```bash
git switch develop_THP
git pull
```

> **Atenção:** o desenvolvimento da Dupla 3 é feito na `develop_THP`. Não crie outra branch pessoal nem faça commit na `main`. O que a dupla precisa fazer está no [`CHECKLIST.md`](CHECKLIST.md).

---

## 🔗 Passo 1 — Clonar o Repositório Remoto

Clone o repositório para a sua máquina local. Substitua `<URL_DO_REPOSITORIO>` pela URL real do repositório do grupo (disponível no GitHub, botão verde "Code").

```bash
git clone <URL_DO_REPOSITORIO>
```

Exemplo:
```bash
git clone https://github.com/seu-grupo/CoreERP_PI.git
```

Após o clone, entre na pasta do projeto:
```bash
cd CoreERP_PI
```

---

## ⚙️ Passo 2 — Configurar seu Usuário Git (se ainda não configurou)

Antes de fazer qualquer commit, configure seu nome e e-mail (use os mesmos da sua conta GitHub):

```bash
git config --global user.name "Seu Nome Completo"
git config --global user.email "seu-email@exemplo.com"
```

---

## 🌿 Passo 3 — Criar sua Branch Pessoal

Cada membro do grupo obrigatoriamente deve criar uma branch com seu próprio nome. Isso garante que o trabalho de cada pessoa fique separado e organizado.

```bash
git checkout -b nome-do-membro
```

Exemplos:
```bash
git checkout -b joao-silva
git checkout -b maria-oliveira
git checkout -b pedro-souza
```

> **Dica:** Use letras minúsculas e hífens no lugar de espaços. Evite acentos e caracteres especiais.

Para confirmar em qual branch você está:
```bash
git branch
```
*(A branch com `*` na frente é a branch ativa no momento).*

---

## 📤 Passo 4 — Publicar sua Branch no Repositório Remoto

Após criar sua branch local, publique-a no GitHub para que os demais membros do grupo possam visualizá-lá:

```bash
git push -u origin nome-do-membro
```

Exemplo:
```bash
git push -u origin joao-silva
```
O parâmetro `-u` configura o rastreamento automático. Nos próximos *pushes*, basta usar apenas `git push`.

---

## 💻 Passo 5 — Fluxo de Trabalho do Dia a Dia

Sempre que for trabalhar no projeto, siga este fluxo:

1. **Certifique-se de estar na sua branch:**
   ```bash
   git checkout nome-do-membro
   ```

2. **Atualize sua branch com as mudanças da `main` (faça isso regularmente):**
   ```bash
   git pull origin main
   ```

3. Faça suas alterações nos arquivos normalmente no IntelliJ.

4. **Adicione os arquivos alterados ao stage:**
   ```bash
   # Adicionar todos os arquivos modificados
   git add .
   
   # Ou adicionar um arquivo específico
   git add caminho/do/arquivo.java
   ```

5. **Faça o commit com uma mensagem descritiva:**
   ```bash
   git commit -m "Descrição clara do que foi feito"
   ```
   *Exemplos de boas mensagens de commit:*
   - `git commit -m "Adiciona entidade Cliente no model"`
   - `git commit -m "Implementa ClienteEmMemoriaDAO"`
   - `git commit -m "Corrige validação de CPF no service"`

6. **Envie suas alterações para o GitHub:**
   ```bash
   git push
   ```

---

## 🔄 Passo 6 — Sincronizar com o Código Base da `main`

Caso novos arquivos ou atualizações sejam adicionados à `main`, siga os passos abaixo para trazer essas mudanças para sua branch:

1. Certifique-se de estar na sua branch:
   ```bash
   git checkout nome-do-membro
   ```
2. Busque as atualizações remotas:
   ```bash
   git fetch origin
   ```
3. Integre as mudanças da `main` na sua branch:
   ```bash
   git merge origin/main
   ```
   *Se houver conflitos, o Git indicará os arquivos. Resolva os conflitos no editor, salve os arquivos e então:*
   ```bash
   git add .
   git commit -m "Resolve conflitos com a main"
   ```

---

## 🚀 Push do Código Base da `main` (Responsável pelo Grupo)

Para enviar o código base inicial criado no IntelliJ para a branch `main`:

```bash
git checkout main
git add .
git commit -m "Adiciona código base inicial do projeto ERP"
git push origin main
```

---

## 📌 Resumo dos Comandos Principais

| Ação | Comando |
| :--- | :--- |
| **Clonar repositório** | `git clone <URL>` |
| **Ver branch atual** | `git branch` |
| **Criar e mudar de branch** | `git checkout -b nome-branch` |
| **Mudar para uma branch existente** | `git checkout nome-branch` |
| **Entrar numa branch que já está no GitHub** | `git switch develop_THP` |
| **Atualizar com a main** | `git pull origin main` |
| **Adicionar arquivos ao stage** | `git add .` |
| **Fazer commit** | `git commit -m "mensagem"` |
| **Enviar para o GitHub** | `git push` |
| **Publicar branch nova** | `git push -u origin nome-branch` |

---

## ❓ Dúvidas Frequentes

- **Posso fazer commit direto na `main`?** Não. A `main` é reservada para a versão final do projeto. Todo desenvolvimento deve ser feito na sua branch pessoal.
- **Perdi minha branch local, e agora?** Se a branch já foi publicada no GitHub, recupere-a com:
  ```bash
  git checkout -b nome-do-membro origin/nome-do-membro
  ```
- **Como ver todas as branches do projeto?**
  ```bash
  git branch -a
  ```
