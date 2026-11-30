# Roteiro da Apresentação Final: EmiteJá (Grupo 04, 03/12)

Tempo: **15 minutos** de apresentação + **10 minutos** de perguntas. A demonstração é a parte principal.

## Antes de começar (preparar na véspera)

1. `resetar.bat` para começar com os dados iniciais (5 motos, 3 clientes, nenhum documento).
2. `testar.bat` uma vez com internet, para o Maven e o JUnit ficarem em cache.
3. Deixar abertos: IntelliJ com o projeto, `docs/arquitetura.md` (diagrama de classes) e um terminal na pasta.
4. Ter à mão: `dados/emiteja.json` (vai ser criado na demonstração) e `docs/relatorio-de-validacao.md`.

## Divisão do tempo

| Tempo | Quem | Parte |
|---|---|---|
| 0:00 a 2:00 | Kayk | Problema, escopo e relação venda com documento |
| 2:00 a 4:00 | Kayk | Arquitetura em camadas e diagrama de classes |
| 4:00 a 10:00 | Abraão | Demonstração do sistema funcionando |
| 10:00 a 12:30 | Ednaldo | Padrões de projeto e extensão (Variante C) |
| 12:30 a 15:00 | Ednaldo e Kayk | Testes, defeitos intencionais, melhoria e uso de IA |

## 1. Contextualização (Kayk)

- Rota Motos: duas vendas para a mesma moto, nota emitida duas vezes por clique repetido, vendedor sem saber o estado da nota.
- Escopo: venda de moto + emissão **simulada** do documento. A venda é a origem; o resultado volta para a venda e o estoque.
- Quatro casos de uso: UC01 vender, UC02 emitir, UC03 cancelar, UC04 configurar. Dez regras (RN01 a RN10). Três perfis: Gerente, Vendedor, Contador.

## 2. Arquitetura (Kayk)

- Mostrar a tabela de camadas em `docs/arquitetura.md`: modelo, serviço (`Loja`), contratos de repositório, persistência JSON, integração, app.
- Frase chave: "A tela só fala com a Loja. A Loja recebe repositórios, autorizador e relógio pelo construtor; por isso os testes usam banco em memória sem mudar o código."
- Diagrama de classes: apontar `Loja`, `DocumentoFiscal` + `EstadoDocumento`, `PoliticaImposto` e filhas, `Banco` implementando os contratos.

## 3. Demonstração (Abraão): rodar `rodar.bat`

| # | Passo na tela | O que dizer |
|---|---|---|
| 1 | Entrar como **marcos** (Vendedor). Menu 1 | 5 motos disponíveis, dados fictícios |
| 2 | Menu 7: vender **CG 160** para **Maria**, PIX | Resumo com imposto previsto; documento Autorizado, protocolo SIM-V-0001; e-mail simulado no console |
| 3 | Menu 8: pedir de novo a emissão da V-0001 | **Repetição**: mesmo documento nº 1; chamadas ao autorizador não mudam (RN01/RN02) |
| 4 | Menu 7 de novo: a CG 160 nem aparece. Menu 10 (cancelar) | **Permissão**: "O perfil Vendedor não tem permissão para cancelar documento" |
| 5 | Menu 13: entrar como **sandra**. Menu 11: cenário **Indisponível** | Configuração só da gerente (UC04) |
| 6 | Menu 7: vender **Fazer 250** para a Auto Peças | Fica **Pendente** (RN07) |
| 7 | Menu 11: cenário Sucesso. Menu 9: reenviar o documento 2. Menu 4: histórico | Pendente vai para Processando e depois Autorizado; histórico com data e responsável |
| 8 | Menu 10: cancelar o doc 1 com "desistiu" | **Violação**: justificativa com menos de 15 caracteres |
| 9 | Menu 10: cancelar o doc 1 com "Cliente desistiu da compra" | Cancelado; a moto volta para o estoque (RN09) |
| 10 | Menu 10 de novo no doc 1 | **Transição proibida**: só documento autorizado pode ser cancelado |
| 11 | Menu 13: **fabio** (Contador). Tentar menu 7 | Contador só consulta (RN10) |
| 12 | Fechar (0). Abrir `dados/emiteja.json` no editor | Mostrar motos, documentos e histórico gravados |
| 13 | Abrir `rodar.bat` de novo. Menus 3 e 12 | **Persistência**: tudo continua lá depois de reiniciar |

Para o **tudo ou nada** e o **prazo de 24 horas**, rodar `demonstracao.bat` e mostrar os cenários 9 e 11 (o relógio é controlado e o erro de disco é simulado).

## 4. Padrões e extensão (Ednaldo)

Para cada padrão: problema, classes e benefício (detalhes em `docs/arquitetura.md`, seção 5).

- **Strategy:** `PoliticaImposto` com A, B e C. O imposto fica gravado no documento (RN06).
- **Observer:** a `Loja` avisa `NotificadorCliente` e `PainelDocumentos` **depois** de gravar; operação desfeita não avisa.
- **Factory Method:** `CriadorObservador.criarObservador()` é abstrato e cada subclasse sobrescreve; `cadastrarNaLoja()` é o passo comum.
- **Singleton:** `PainelDocumentos.getInstancia()`; justificar a visão única e o efeito nos testes (`limpar()`).
- **Extensão ao vivo:** sandra, menu 11, Variante C, vender a Biz 125 (R$ 13.490,00): imposto de R$ 809,40. Mostrar `git show --stat` do commit da extensão: acrescentado `PorFaixaDePreco`, modificada uma linha em `CatalogoPoliticas`, reutilizado o resto.

## 5. Testes, validação e melhoria (Ednaldo e Kayk)

- Rodar `testar.bat` ao vivo: 65 testes, BUILD SUCCESS.
- Mostrar um teste de fronteira (`rn08FronteiraDaJustificativa`: 14 recusa, 15 aceita) e um de repetição (`repeticaoNaoDuplicaEfeito`).
- Defeitos intencionais: mostrar no relatório o `<` trocado por `<=` e o `carregar()` comentado, com o teste falhando.
- Melhoria: contador `static` do número do documento virou número calculado pelos dados gravados (antes e depois no relatório).
- Uso de IA: três interações em `docs/uso-de-ia.md`.

## Perguntas prováveis (todos devem saber responder)

**Onde está a regra de que só a gerente cancela?** Em `Perfil` (enum com as permissões) e em `ControleDeAcesso.exigir()`, chamado no começo de `Loja.cancelar()`. É a camada de serviço, antes de qualquer mudança.

**Como vocês garantem tudo ou nada com arquivo?** `Banco.executar()`: roda a operação na memória e grava o JSON inteiro de uma vez (arquivo `.tmp` e depois move atômico). Se der exceção, chama `carregar()` e volta ao último estado gravado.

**O que acontece se clicar duas vezes em emitir?** `solicitarEmissao()` busca pelo código da venda e devolve o documento existente, sem chamar o autorizador e sem gravar. O teste conta chamadas e gravações.

**Por que Factory Method e não um if?** Porque a criação é delegada a um método abstrato sobrescrito pelas subclasses (`criarObservador()`), e o `Main` só usa a classe base. Um `if` estático não é o padrão.

**Qual o problema do Singleton?** É estado global: os testes precisam limpar o painel, e não dá para trocar por outro. Por isso o painel só guarda uma visão; os dados oficiais ficam no `Banco`.

**Como o documento sabe se pode mudar de estado?** `EstadoDocumento.podeIrPara()`; `DocumentoFiscal.mudarEstado()` sempre consulta essa máquina antes de mudar.

**Por que Dinheiro e não double?** `double` erra centavos (0,1 + 0,2). `Dinheiro` usa `BigDecimal` com duas casas e não aceita negativo.

## Pequenas alterações que o professor pode pedir (treinar)

| Pedido | Onde mexer | Teste para provar |
|---|---|---|
| Justificativa mínima de 20 caracteres | `DocumentoFiscal.TAMANHO_MINIMO_JUSTIFICATIVA` | ajustar `rn08FronteiraDaJustificativa` para 19/20 |
| Prazo de cancelamento de 48 horas | `DocumentoFiscal.PRAZO_CANCELAMENTO` | ajustar `rn08FronteiraDoPrazo` |
| Vendedor também pode cancelar | `Perfil.VENDEDOR` (acrescentar `Permissao.CANCELAR`) | `autorizacaoNegadaNaCamadaDeServico` passa a falhar nesse ponto; ajustar |
| 5 tentativas antes de rejeitar | `DocumentoFiscal.MAX_TENTATIVAS` | `rn07TerceiraIndisponibilidadeRejeita` usa a constante |
| Nova política (por exemplo, isenção para até 125 cc) | nova subclasse de `PoliticaImposto` + uma linha em `CatalogoPoliticas` | teste parametrizado igual ao da Variante C |
