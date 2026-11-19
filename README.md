# CoreERP — Front-end (branch `develop-FrontEnd`)

Branch do **front-end** do CoreERP (Sabor e Magia Confeitaria). Ela guarda duas coisas:

| Parte | Situação | Onde fica |
| :--- | :--- | :--- |
| **Telas** (design) | Em andamento | `design/` |
| **Código** do front | Stack **a definir** | (ainda não existe) |

> **Por enquanto esta branch tem só as telas.** O código entra depois que o grupo aprovar o design e decidir a stack.

---

## Estrutura

```
CoreERP_PI/  (branch develop-FrontEnd)
├── README.md
├── .gitignore
└── design/
    ├── CoreERP-design.figcraft     arquivo de design de todas as telas
    ├── exportacoes/                PDFs exportados das telas, para revisão do grupo
    │   └── M01-login.pdf
    └── logo/                       identidade visual
        ├── logo-completa.png           símbolo + "CoreERP", para fundos claros
        ├── logo-completa-clara.png     versão clara, para fundos escuros (gradiente da marca)
        ├── simbolo.png                 só o símbolo
        ├── simbolo-claro.png           símbolo claro, para fundos escuros
        ├── icone-janela.png            ícone do aplicativo
        ├── original/logo-original.jpeg imagem original (com fundo branco, NÃO usar nas telas)
        └── scripts/                    scripts Python (Pillow) que geram os PNGs
```

---

## Telas

- O arquivo `design/CoreERP-design.figcraft` é aberto no **FigCraft**.
- Cada módulo vira um PDF em `design/exportacoes/`, com o código do módulo no nome (`M01-login.pdf`, `M02-dashboard.pdf`, ...).
- **Fluxo:** toda mudança de tela é feita primeiro no `.figcraft`. Depois que o grupo aprova, ela passa para o código.
- Não suba backups do `.figcraft` (`*.backup*.figcraft`). O histórico do Git já guarda as versões anteriores.

### Regras da logo

- **Nunca com fundo branco**: use sempre os PNGs transparentes de `design/logo/`.
- Em **fundo escuro** (barra lateral e login), use a versão **clara**. Em **fundo claro**, use a original.
- O nome "CoreERP" não aparece como texto na marca das telas: no lugar dele vai a **logo completa**.
- Tamanhos no design: barra lateral com 32 px de altura; login com 60 px.

### Gerar os PNGs da logo de novo

Precisa de Python 3 com o Pillow (`pip install pillow`). Rode de dentro de `design/logo/`:

```bash
python scripts/extrai.py  original/logo-original.jpeg simbolo.png
python scripts/clara.py   simbolo.png        simbolo-claro.png
python scripts/icone.py   simbolo-claro.png  icone-janela.png
python scripts/completa.py original/logo-original.jpeg   # gera logo-completa.png e logo-completa-clara.png
```

---

## Código (stack a definir)

Ainda não tem código nesta branch. Quando o grupo escolher a stack, o código entra numa pasta própria (ex.: `app/`), e este README passa a explicar como instalar e rodar.

---

## Regras desta branch

- Esta branch **começou do zero** e não tem o histórico do código Java do projeto.
- **Não faça merge** dela na `main` nem nas branches `develop-*`, e não faça o contrário. O código Java continua nas outras branches.
- Os commits seguem o padrão do projeto: `feat:`, `fix:`, `docs:`, `chore:`... (veja o README da `main`).
