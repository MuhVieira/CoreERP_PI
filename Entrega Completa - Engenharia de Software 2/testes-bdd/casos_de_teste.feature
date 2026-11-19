# language: pt

Funcionalidade: Registrar pedido (UC27)
  Como operadora de atendimento
  Quero registrar o pedido com o cliente identificado pelo telefone
  Para não precisar procurar os dados do cliente nas conversas

  @CT01 @RF11
  Cenário: Cliente recorrente identificado pelo telefone
    Dado que a cliente "Ana" está cadastrada com o telefone "(19) 99999-0001"
    Quando a operadora informa o telefone "(19) 99999-0001"
    Então o sistema carrega o nome e os endereços da cliente
    E nenhum cadastro novo é criado

  @CT02 @RF11
  Cenário: Cliente novo cadastrado no primeiro pedido
    Dado que nenhum cliente tem o telefone "(19) 99999-0002"
    Quando a operadora informa o telefone "(19) 99999-0002"
    E cadastra o cliente com o nome "Bruno"
    Então o cliente é gravado com nome e telefone
    E fica vinculado ao pedido

  @CT03 @RF01 @RF12
  Cenário: Encomenda para um dia com capacidade livre
    Dado que o dia 20/12/2026 tem capacidade de produção livre
    Quando a operadora registra a encomenda de 1 bolo de chocolate,
      sem personalização, para 20/12/2026
    Então o pedido é gravado com o status "Aguardando Pagamento/Aprovação"
    E o pedido aparece na agenda de 20/12/2026

  @CT04 @RF01 @RN07
  Cenário: Preço do item personalizado
    Dado que o bolo custa R$ 90,00
    E que o adicional de morango custa R$ 8,00
    Quando a operadora adiciona morango e remove nozes do bolo
    Então o total do pedido é R$ 98,00

  @CT05 @RF12
  Cenário: Encomenda para um dia sem capacidade
    Dado que a capacidade diária de 20/12/2026 já foi atingida
    Quando a operadora tenta registrar uma encomenda para 20/12/2026
    Então o sistema avisa que o dia está sem capacidade
    E nenhum pedido é gravado

  @CT06 @RF07 @RN02
  Cenário: Sinal mínimo da grande encomenda
    Dado que o sinal mínimo está configurado em 50%
    E que a encomenda de casamento de R$ 1.200,00 é uma grande encomenda
    Quando a operadora registra a encomenda
    Então o sistema exibe o sinal mínimo de R$ 600,00

  @CT07 @RF07
  Cenário: Pedido comum sem sinal mínimo
    Dado um pedido comum de R$ 80,00
    Quando a operadora registra o pedido
    Então o pedido é gravado sem exigência de sinal mínimo

Funcionalidade: Liberar pedido para produção (UC37)
  Como responsável pela produção
  Quero liberar o pedido para a cozinha com o estoque baixado
  Para produzir só o que foi pago e saber o que falta

  @CT13 @RF07 @RN02
  Cenário: Grande encomenda sem o sinal mínimo
    Dado uma grande encomenda de R$ 1.200,00 com R$ 300,00 de sinal pago
    Quando o operador libera o pedido para produção
    Então o sistema bloqueia a liberação com o aviso "falta o sinal"
    E o status do pedido não muda

  @CT14 @RF07 @RN02
  Cenário: Grande encomenda com o sinal mínimo
    Dado uma grande encomenda de R$ 1.200,00 com R$ 600,00 de sinal pago
    Quando o operador libera o pedido para produção
    Então o status do pedido passa a "Em Produção"

  @CT15 @RF02 @RF10 @RN03
  Cenário: Liberação com estoque suficiente
    Dado um pedido comum com todos os insumos em estoque
    Quando o operador libera o pedido para produção
    Então o sistema grava uma saída de produção por insumo do pedido
    E o status do pedido passa a "Em Produção"
    E a comanda é impressa na cozinha

  @CT16 @RF02 @RN10
  Cenário: Estoque insuficiente com confirmação do operador
    Dado um pedido que consome 2 kg de farinha
    E que o estoque de farinha é de 1,5 kg
    Quando o operador libera o pedido para produção
    E confirma o alerta de estoque insuficiente
    Então a produção é liberada
    E o saldo de farinha fica em -0,5 kg

  @CT17 @RF02 @RN10
  Cenário: Estoque insuficiente sem confirmação do operador
    Dado um pedido que consome 2 kg de farinha
    E que o estoque de farinha é de 1,5 kg
    Quando o operador libera o pedido para produção
    Mas não confirma o alerta de estoque insuficiente
    Então nenhuma movimentação é gravada
    E o pedido continua "Aguardando Pagamento/Aprovação"

  @CT18 @RF02 @RN07
  Cenário: Baixa de estoque com personalização
    Dado um bolo "sem nozes" e "com adicional de morango"
    Quando o operador libera o pedido para produção
    Então a baixa de estoque não inclui as nozes
    E a baixa de estoque inclui o morango

  @CT22 @RF01 @RF10
  Cenário: Observação do item na comanda
    Dado um item com a observação "Feliz aniversário, Ana"
    Quando o operador libera o pedido para produção
    Então a frase aparece na comanda impressa
    E a frase aparece na tela da cozinha

  @CT21 @RF02 @RN08
  Cenário: Cancelamento de pedido em produção
    Dado um pedido com o status "Em Produção"
    Quando o operador cancela o pedido
    Então o sistema exige o registro da perda
    E grava as movimentações de perda dos insumos

Funcionalidade: Entregar o pedido (UC40 e UC49)
  Como operador
  Quero registrar a saída de cada pedido
  Para saber quem levou o pedido e quanto custou a entrega

  @CT19 @RF01
  Cenário: Pedido de retirada no balcão
    Dado um pedido de retirada com o status "Pronto"
    Quando o cliente retira o pedido no balcão
    Então o pedido segue para a conclusão sem passar por "Em Rota"

  @CT20 @RF08
  Cenário: Saída do pedido para entrega
    Dado um pedido de entrega com o status "Pronto"
    Quando o operador registra a saída com o entregador e o custo de R$ 8,00
    Então o status do pedido passa a "Em Rota"
    E a entrega fica gravada com o custo de R$ 8,00

  @CT20 @RF08
  Cenário: Segunda entrega para o mesmo pedido
    Dado um pedido que já tem uma entrega registrada
    Quando o operador tenta registrar outra entrega para o mesmo pedido
    Então o sistema recusa o registro

Funcionalidade: Concluir pedido (UC33)
  Como operadora de atendimento
  Quero concluir o pedido só com o saldo quitado ou com exceção autorizada
  Para não perder o controle do que cada cliente ainda deve

  @CT08 @RF07 @RN04
  Cenário: Pedido já quitado
    Dado um pedido de R$ 300,00 com R$ 300,00 pagos
    Quando a operadora conclui o pedido
    Então o status do pedido passa a "Concluído"
    E nenhuma cobrança é feita

  @CT09 @RF04 @RF06
  Cenário: Pagamento do saldo com taxa da forma de pagamento
    Dado um pedido com saldo devedor de R$ 150,00
    E que a taxa do cartão de débito está configurada em 2%
    Quando o cliente paga o saldo no débito
    E a operadora registra o pagamento
    Então o pagamento é gravado com taxa de R$ 3,00 e líquido de R$ 147,00
    E o saldo devedor fica zerado
    E o status do pedido passa a "Concluído"

  @CT10 @RF18 @RN04
  Cenário: Exceção de saldo autorizada
    Dado um pedido com saldo devedor de R$ 50,00
    E que o cliente não paga o saldo
    Quando o usuário Administrativo registra a exceção com justificativa
    Então a exceção é gravada com o usuário, a data e a hora
    E o status do pedido passa a "Concluído"

  @CT11 @RF07 @RN04
  Cenário: Exceção de saldo negada
    Dado um pedido com saldo devedor de R$ 50,00
    E que o cliente não paga o saldo
    Quando a exceção de saldo é negada
    Então nada é gravado
    E o pedido continua com saldo pendente

  @CT12 @RF09 @RN06
  Esquema do Cenário: Nota fiscal só para pedido concluído
    Dado um pedido <situacao>
    Quando o usuário pede a emissão da nota fiscal
    Então a emissão é <resultado>

    Exemplos:
      | situacao                        | resultado |
      | concluído (CT08)                | liberada  |
      | com saldo pendente (CT11)       | bloqueada |
