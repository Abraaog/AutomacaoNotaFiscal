# EmiteJá: Roteiro Completo da Apresentação Final

**Grupo 04 | APS 2026.2 | Prof. Dorgival Netto | Apresentação em 03/12/2026**
**Tempo:** 15 minutos de apresentação + 10 minutos de perguntas. **Todos falam.**

Este roteiro tem três partes:

- **Parte A: Estudar antes** (o que cada um precisa saber explicar sem olhar).
- **Parte B: A apresentação, slide por slide** (fala de cada um, o que mostrar na tela).
- **Parte C: Perguntas do professor** (respostas prontas e pequenas alterações para treinar).

Regra de ouro do professor: **"priorizar a demonstração do sistema em funcionamento"** e **"evitar percorrer todas as classes ou ler o relatório"**. Nas perguntas ele escolhe **qualquer um** de nós, e a alteração de código é feita **sem consulta à IA** (pode consultar o próprio código e a documentação). Por isso, todos estudam a Parte A inteira, não só a própria parte.

---

## Divisão de quem fala

| Bloco | Slides | Quem | Tempo |
|---|---|---|---|
| 1. Problema, desafio, escopo e arquitetura | 1 a 6 | **Kayk** | 4 min |
| 2. Estados, contrato e demonstração ao vivo | 7 a 11 | **Abraão** | 5 min 30 s |
| 3. Padrões de projeto e extensão | 12 a 15 | **Ednaldo** | 3 min 30 s |
| 4. Testes, defeitos, melhoria e IA | 16 a 20 | **Kayk** (16 e 17), **Ednaldo** (18), **Abraão** (19 e 20) | 2 min |

Quem não está falando: um passa os slides, o outro fica com o sistema aberto, pronto para a demonstração.

---

# PARTE A: ESTUDAR ANTES

## A1. O desafio do Grupo 04, frase por frase

O professor escreveu este desafio só para nós. **Cada frase é um item que ele vai conferir.** Decorem onde está cada um.

| O que o desafio pede | O que fizemos | Onde está (código) | Como mostrar |
|---|---|---|---|
| "O registro do tema reúne emissão de nota e venda de motos. **Declarar o escopo adotado e a relação** entre esses elementos." | A **venda é a origem do documento**. Toda venda confirmada gera **exatamente um** documento. O resultado volta para a venda e o estoque: Autorizado deixa a moto **Vendida**; Cancelado cancela a venda e devolve a moto como **Disponível**. | `Venda` tem a `Moto`; `DocumentoFiscal` tem a `Venda` (1 para 0..1) | Slides 2 e 3; README "Escopo implementado" |
| "Implementar **emissão simulada** de documento **para uma venda válida**" | Só emite se a moto existe e está Disponível e se o cliente existe com CPF/CNPJ válido. Todo documento sai com "SEM VALOR FISCAL, SIMULAÇÃO". | `Loja.vender()`, `Moto.reservar()`, `Cliente` (valida CPF/CNPJ) | Demonstração: CG 160 para a Maria |
| "**estados de processamento**" | 6 estados: Rascunho, Processando, Autorizado, Rejeitado, Pendente, Cancelado. Transição proibida lança erro. | `EstadoDocumento.podeIrPara()` | Slide 7; histórico do documento (menu 4) |
| "**prevenção de emissão duplicada**" | Chave de idempotência = **código da venda**. Pedir a emissão de novo **devolve o mesmo documento**, sem chamar o autorizador e sem gravar. | `Loja.solicitarEmissao()` + `RepositorioDocumentos.buscarPorVenda()`; o simulador também guarda a chave `VENDA-<código>` | Menu 8; teste `repeticaoNaoDuplicaEfeito` |
| "Utilizar um **contrato de integração** com **resposta simulada de sucesso e falha**" | Interface `Autorizador` (o contrato). `AutorizadorSimulado` responde **Sucesso**, **Rejeição** (falha de negócio) ou **Indisponível** (falha técnica). | `integracao/Autorizador`, `AutorizadorSimulado`, `RequisicaoAutorizacao`, `RespostaAutorizador` | Menu 11 troca o cenário; com Indisponível, o documento fica Pendente |
| "Não se exige emissão fiscal real nem acesso a serviços governamentais" | Nada sai do computador. Sem SEFAZ e sem internet para rodar. | `AutorizadorSimulado` | Falar no slide 3 |
| "**Variar uma política** de validação ou cálculo **explicitamente didática**" | **Imposto didático** com 3 variantes (Strategy): **A** 10% fixo; **B** por cilindrada (8%, 12%, 18%); **C** por faixa de preço (6%, 10%, 14%). O documento **grava** a política usada e não recalcula depois. | `PoliticaImposto`, `AliquotaUnica`, `PorCilindrada`, `PorFaixaDePreco`, `CatalogoPoliticas` | Menu 11 troca a política; nova venda mostra outro imposto |

**Frase para decorar (o Kayk abre com ela):** "No EmiteJá, a venda é a origem do documento: cada venda confirmada gera um único documento simulado, que passa por estados de processamento, é enviado a um autorizador por um contrato de integração e, conforme a resposta, deixa a moto vendida ou a devolve ao estoque."

## A2. As exigências gerais e onde atendemos

| Exigência (orientações da Unidade III) | Nosso número | Onde |
|---|---|---|
| 4 casos de uso, 2 além de CRUD | UC01 Registrar e confirmar venda; UC02 Emitir documento; UC03 Cancelar documento; UC04 Configurar política e cenário | README, matriz |
| 6 regras, com mudança de estado, consistência e política com 2 alternativas | 10 regras (RN01 a RN10). Estado: RN03, RN07. Consistência: RN04, RN05, RN09. Política: RN06 (A, B, C) | matriz |
| 2 perfis, checados no serviço | 3 perfis: Vendedor, Gerente, Contador. `ControleDeAcesso.exigir()` no começo de cada método de escrita da `Loja` | `servico/ControleDeAcesso.java` |
| Java com versão declarada | Java 17 | README, `pom.xml` |
| MVC ou camadas | modelo, servico, repositorio, persistencia, integracao, app | slide 5 |
| Persistência real e reinício | `dados/emiteja.json` | demonstração |
| Tudo ou nada | `Banco.executar()` desfaz em caso de erro; gravação em temporário + move atômico | cenário 11 do console |
| Repetição sem efeito duplicado + teste | `solicitarEmissao()` + `LojaTest.repeticaoNaoDuplicaEfeito` | menu 8 |
| 4 padrões GoF de 2 categorias, 1 teste por padrão | Strategy, Observer (comportamento); Factory Method, Singleton (criação); Facade (estrutura). Extras: Template Method, Null Object | `PadroesTest` |
| Extensão com um padrão | Variante C com Strategy | slide 15 |
| 4 ADRs | arquitetura, persistência, padrões, testes | `docs/registros-de-decisao.md` |
| JUnit, 12 cenários, fronteiras, autorização negada, transição proibida | 65 execuções, 38 métodos | `./mvnw test` |
| 2 defeitos intencionais + melhoria | fronteira da RN08; tirar o desfazer da transação; melhoria do contador estático | relatório de validação |
| Uso de IA com 3 interações | Claude Code; 3 interações | `docs/uso-de-ia.md` |

## A3. Os dados fictícios (decorar)

**Usuários** (sem senha; escolhe ao entrar):

| Login | Nome | Perfil | Pode |
|---|---|---|---|
| `marcos` | Marcos Lima | Vendedor | vender, pedir a emissão de novo, reenviar, consultar |
| `sandra` | Sandra Melo | Gerente | tudo: cadastrar motos e clientes, vender, **cancelar**, **configurar** política e cenário |
| `fabio` | Fábio Costa | Contador | **só consulta** (RN10) |

**Motos:**

| Moto | Cilindrada | Preço | Imposto A (10%) | Imposto B (cilindrada) | Imposto C (faixa de preço) |
|---|---|---|---|---|---|
| Biz 125 | 125 cc | R$ 13.490,00 | R$ 1.349,00 | 8% = R$ 1.079,20 | 6% = R$ 809,40 |
| CG 160 Fan | 160 cc | R$ 15.990,00 | R$ 1.599,00 | 8% = R$ 1.279,20 | 6% = R$ 959,40 |
| Fazer 250 | 250 cc | R$ 22.990,00 | R$ 2.299,00 | 12% = R$ 2.758,80 | 10% = R$ 2.299,00 |
| XRE 300 Sahara | 299 cc | R$ 28.990,00 | R$ 2.899,00 | 12% = R$ 3.478,80 | 10% = R$ 2.899,00 |
| CB 500F | 471 cc | R$ 42.990,00 | R$ 4.299,00 | 12% = R$ 5.158,80 | 14% = R$ 6.018,60 |

Fronteiras: **B**: até 160 cc = 8%, até 500 cc = 12%, acima = 18%. **C**: até R$ 20.000,00 = 6%, até R$ 40.000,00 = 10%, acima = 14%. A CG 160 está **exatamente na fronteira** de 160 cc e paga 8%, porque o limite é "até 160".

**Clientes:** Maria Souza (CPF), Auto Peças Rio Tinto LTDA (CNPJ), João Pereira (CPF).

**Voltar ao início:** `resetar.bat` apaga a pasta `dados/`; na próxima execução os dados acima são recriados.

## A4. O caminho de uma venda entre as camadas (todos devem saber contar)

O professor pode pedir: "acompanhe a execução entre as classes". Este é o caminho:

1. **Tela** (`app/TelaVenda.registrarVenda()`): o usuário escolhe moto, cliente e forma de pagamento. A tela **não tem regra**; só chama a `Loja`.
2. **Serviço** (`servico/Loja.vender()`):
   - primeira linha: `ControleDeAcesso.exigir(usuario, Permissao.VENDER)`. Se for o contador, para aqui com erro (RN10);
   - abre a transação: `transacao.executar(() -> { ... })`.
3. **Dentro da transação:**
   - busca a moto e o cliente nos **repositórios** (interfaces `RepositorioMotos` e `RepositorioClientes`). Se não existir: "Moto não encontrada";
   - calcula o próximo número a partir dos dados gravados (`proximoNumero()`);
   - cria a **`Venda`** (código `V-0001`): o construtor chama `moto.reservar()`; moto não Disponível dá erro (RN03);
   - cria o **`DocumentoFiscal`** com a **política ativa** (Strategy): o imposto é calculado e gravado (RN06);
   - `enviar(documento)`: vai para Processando e a `Loja` chama o **contrato `Autorizador`**:
     - **Sucesso**: Autorizado, com protocolo; a moto fica **Vendida**;
     - **Rejeição**: Rejeitado, com motivo;
     - **Indisponível**: Pendente; na 3ª tentativa sem resposta, Rejeitado (RN07);
   - salva a moto e o documento.
4. **Fim da transação** (`Banco.executar()`): grava tudo **de uma vez** em `dados/emiteja.json` (temporário + move atômico). Se qualquer passo lançou erro, o `catch` chama `carregar()` e a memória volta ao último estado gravado: **nada fica pela metade**.
5. **Depois de gravar**, a `Loja` avisa os **observadores** (Observer): o `NotificadorCliente` "manda e-mail" (aparece no console) e o `PainelDocumentos` (Singleton) atualiza a linha do documento.

## A5. Máquina de estados (saber desenhar de cabeça)

```
Rascunho ──► Processando ──► Autorizado ──► Cancelado (fim)
                │   ▲
                │   ├──── Pendente   (sem resposta; reenvia)
                │   └──── Rejeitado  (resposta "não"; reenvia)
                ├──► Pendente
                └──► Rejeitado
```

Regra no código (`EstadoDocumento.podeIrPara()`):
- Rascunho, Pendente e Rejeitado só vão para **Processando**;
- Processando vai para **Autorizado**, **Rejeitado** ou **Pendente**;
- Autorizado só vai para **Cancelado**;
- Cancelado **não vai para nenhum** estado.

Qualquer outra transição lança erro. Testes: `transicoesProibidasSaoRecusadas` e `canceladoNaoVaiParaNenhumEstado`.

## A6. Os padrões de projeto (problema, classes, benefício, teste)

| Padrão | Categoria | Problema que resolveu | Classes e métodos | Benefício | Teste |
|---|---|---|---|---|---|
| **Strategy** | comportamento | A gerente quer comparar formas de calcular o imposto. Um `switch` dentro do documento mudaria a emissão a cada regra nova. | `PoliticaImposto` (abstrata: `calcular()` final, `aliquota()` abstrato); `AliquotaUnica` (A), `PorCilindrada` (B), `PorFaixaDePreco` (C); `Loja.trocarPolitica()` | Trocar a política é trocar um objeto. A Variante C entrou sem mexer na Loja. | `RegrasDoModeloTest.politica*`, `LojaTest.rn06PoliticaGravadaNoDocumento` |
| **Observer** | comportamento | Quando o documento muda de estado, cliente e painel precisam saber. A Loja não deveria conhecer cada interessado. | `ObservadorDocumento` (interface); `NotificadorCliente`, `PainelDocumentos`; `Loja.cadastrarObservador()` e `avisarObservadores()` | Novo interessado entra sem mexer na Loja. Aviso só **depois** de gravar: operação desfeita não gera aviso falso. | `PadroesTest.observerSoRecebeOQueFoiGravado` |
| **Factory Method** | criação | O `Main` precisa cadastrar observadores sem saber como cada um é montado. | `CriadorObservador` (abstrata) com `criarObservador()` **abstrato** e o passo comum de registrar na Loja; `CriadorNotificadorCliente` e `CriadorPainel` sobrescrevem | O passo comum fica num lugar; cada subclasse decide o que criar. **Não é** `if/else` estático (o professor disse que isso não vale). | `PadroesTest.factoryMethodDelegaACriacao` |
| **Singleton** | criação | O painel mostra a situação atual de cada documento; duas instâncias poderiam mostrar estados diferentes. | `PainelDocumentos.getInstancia()`, construtor privado | Uma visão única. **Custo (saber justificar):** é estado global; nos testes chamamos `limpar()` antes de cada um. Os dados oficiais ficam no `Banco`, não no painel. | `PadroesTest.singletonMantemUmaLinhaPorDocumento` |
| **Facade** | estrutura | A tela não pode enxergar repositórios, autorizador nem observadores. | `Loja` | A tela fala com um objeto só; a persistência muda sem mexer na tela. | todos de `LojaTest` |
| Template Method (extra) | comportamento | Passo fixo com detalhe variável. | `PoliticaImposto.calcular()` chama `aliquota()`; `Banco.executar()` chama `gravar()` e `ler()` | Não repete o cálculo nem a transação | |
| Null Object (extra, não é GoF) | | Cliente sem e-mail obrigaria `if (email == null)` espalhado. | `NotificadorNulo` | Sem teste de nulo | `PadroesTest.nullObjectEvitaTesteDeNulo` |

**Extensão (Variante C, Strategy):**
- **Acrescentado:** `modelo/PorFaixaDePreco.java` e 2 testes (`politicaCRespeitaAsFronteirasDePreco`, `politicaCEntraPeloCatalogoEFuncionaNaVenda`).
- **Modificado:** **uma linha** em `CatalogoPoliticas` (para a opção aparecer no menu 11).
- **Reutilizado sem mudança:** `PoliticaImposto.calcular()`, `Loja`, `DocumentoFiscal`, persistência e tela.

## A7. Persistência e integridade

- **Um arquivo só:** `dados/emiteja.json` guarda motos, clientes e documentos (a venda vai dentro do documento).
- **Por que JSON sem biblioteca:** roda só com o JDK, offline, e o arquivo é legível na apresentação. Escrevemos um leitor/escritor mínimo (`Json`) e um conversor (`ConversorJson`).
- **Tudo ou nada:** a venda mexe em 3 informações: situação da moto, venda e documento. `Banco.executar()` faz a operação na memória e só no fim grava **o arquivo inteiro** em `emiteja.json.tmp`, trocando pelo oficial com `Files.move(..., ATOMIC_MOVE)`. Se o programa cair no meio, o arquivo oficial continua o anterior. Se der erro, o `catch` chama `carregar()` e a memória volta ao último estado gravado.
- **Identificadores únicos:** chassi da moto; CPF/CNPJ do cliente; número do documento; código da venda (V-0001).
- **Referência inexistente:** vender moto ou cliente que não existe dá erro; ao ler o arquivo, documento que aponta para moto inexistente é recusado (`arquivoCorrompidoEhRecusado`).
- **Contratos separados do armazenamento:** `RepositorioMotos`, `RepositorioClientes`, `RepositorioDocumentos` e `Transacao` são interfaces. `BancoArquivo` (disco) e `BancoMemoria` (testes) implementam. Só o `Main` conhece o `BancoArquivo`.

## A8. Testes (números para decorar)

- Comando: `./mvnw test` (ou `testar.bat`). **65 execuções, 38 métodos, 5 classes, 0 falhas, cerca de 1 segundo.**
- Classes: `RegrasDoModeloTest` (32), `DocumentoFiscalTest` (13), `LojaTest` (11), `PersistenciaTest` (5), `PadroesTest` (4).
- 65 é maior que 38 porque os testes **parametrizados** rodam uma vez por partição (por exemplo, vários chassis inválidos).
- **Fronteiras:** cilindrada 160/161 e 500/501; preço 20.000,00/20.000,01 e 40.000,00/40.000,01; justificativa 14/15 caracteres; prazo 24 h / 24 h + 1 min; chassi 16/17/18 caracteres; 2ª/3ª tentativa.
- **Autorização negada:** `LojaTest.autorizacaoNegadaNaCamadaDeServico` (contador vende, vendedor cancela, cadastra moto e configura).
- **Transição proibida:** `DocumentoFiscalTest.transicoesProibidasSaoRecusadas`, `canceladoNaoVaiParaNenhumEstado`.
- **Reproduzíveis:** a classe `Ambiente` monta banco em memória, autorizador simulado e **relógio fixo** (`RelogioAjustavel`); o teste de 24 horas não depende da hora real.

**Os dois defeitos intencionais (o Kayk explica):**
1. **RN08, fronteira da justificativa:** em `DocumentoFiscal.validarCancelamento()`, trocamos `length() < TAMANHO_MINIMO_JUSTIFICATIVA` por `length() <= TAMANHO_MINIMO_JUSTIFICATIVA` (o mínimo é 15). Com exatamente 15 caracteres, a justificativa passou a ser recusada, e o teste de fronteira **falhou**. Restauramos e voltou a passar.
2. **Tudo ou nada:** em `Banco.executar()`, comentamos o `carregar();` do `catch`. O teste `PersistenciaTest.falhaNaGravacaoDesfazTudo` **falhou** (a moto ficou Reservada na memória depois da falha). Restauramos e voltou a passar.

**A melhoria concreta (o Ednaldo explica):**
- **Antes:** o número do documento vinha de um **contador estático** (`private static int proximoNumero = 1;` no `DocumentoFiscal`), e a `Loja` mantinha à mão `motosDisponiveis` e `totalVendas`. Ao reiniciar, o contador voltava a 1 e repetia números; nos testes, um teste interferia no outro; e a contagem podia divergir do estoque real.
- **Depois:** o próximo número é **derivado dos dados gravados** (`Loja.proximoNumero()`: maior número salvo + 1) e a contagem de motos disponíveis é calculada a partir da lista. Uma única fonte de verdade: os dados gravados.
- **Prova:** `PersistenciaTest.dadosSobrevivemAoReinicio` reabre o arquivo e confere que a próxima venda é `V-0003`, documento nº 3.
- Na mesma revisão: a permissão saiu do domínio (`Venda` comparava o texto "Gerente") e foi para `ControleDeAcesso` no serviço, com os enums `Perfil` e `Permissao`.

## A9. Uso de IA (o Abraão explica)

- Ferramenta: **Claude Code**, usada para discutir alternativas, refatorar, rascunhar testes e revisar a documentação.
- Três interações registradas em `docs/uso-de-ia.md`:
  1. **Notificador: classe abstrata ou interface?** Ficou interface, porque é só um contrato.
  2. **Persistência tudo ou nada sem banco de dados:** a ideia do arquivo temporário + move atômico; conferimos com o teste de falha na gravação.
  3. **Erro encontrado: contador estático** do número do documento (é a melhoria do slide 18).
- **Cuidados:** todo código foi executado e testado; os testes feitos com ajuda da IA foram confrontados com as regras do documento de requisitos; sugestões que punham regra na tela foram recusadas.

---

# PARTE B: A APRESENTAÇÃO, SLIDE POR SLIDE

**Preparar 15 minutos antes:**
1. Rodar `resetar.bat` (volta aos dados fictícios).
2. Deixar abertos: os slides (`docs/apresentacao-final.html`, tela cheia com F11), um terminal na pasta do projeto, o projeto num editor (para perguntas sobre código) e o `dados/emiteja.json`.
3. Rodar `./mvnw test` uma vez e deixar o resultado na tela.
4. Testar o projetor ou o compartilhamento de tela.

---

### Slide 1: Capa (Kayk, 15 s)

**Na tela:** "Uma venda, um documento, nunca dois."

**Kayk:** "Boa tarde, professor, boa tarde, turma. Somos o Grupo 04: eu sou o Kayk, este é o Ednaldo e este é o Abraão. Nosso projeto é o **EmiteJá**: automação de emissão de nota fiscal e gestão de venda de motos. A frase que resume o sistema está aqui: uma venda gera um documento, e nunca dois."

### Slide 2: O problema (Kayk, 40 s)

**Na tela:** as três dores da revenda e a frase "a venda é a origem do documento".

**Kayk:** "O cliente fictício é a Rota Motos, uma revenda de motos novas. Ela tinha três problemas: a mesma moto podia ser vendida duas vezes; um clique repetido podia emitir duas notas para a mesma venda; e o vendedor não sabia em que situação a nota estava. A nossa decisão principal foi: **a venda é a origem do documento**. Toda venda confirmada gera exatamente um documento, e o resultado desse documento volta para a venda e para o estoque: se for autorizado, a moto fica Vendida; se for cancelado, a venda é cancelada e a moto volta a ficar Disponível."

### Slide 3: O desafio do Grupo 04 (Kayk, 50 s)

**Na tela:** as frases do desafio, cada uma com onde foi atendida.

**Kayk:** "O senhor deu um desafio específico para o nosso tema, e este slide mostra cada parte dele. Primeiro, **declarar o escopo e a relação entre nota e venda**: é o que acabei de falar. Segundo, **emissão simulada para uma venda válida**: só emitimos se a moto estiver disponível e o cliente tiver CPF ou CNPJ válido, e todo documento sai marcado como 'sem valor fiscal'. Terceiro, **estados de processamento**: são seis, e o Abraão vai mostrar. Quarto, **prevenção de emissão duplicada**: a chave é o código da venda. Quinto, **contrato de integração com sucesso e falha**: a interface `Autorizador`, com um simulador que responde sucesso, rejeição ou indisponível. E sexto, **uma política didática variável**: um imposto didático com três variantes. Nada acessa serviço do governo."

### Slide 4: Casos de uso, regras e perfis (Kayk, 40 s)

**Na tela:** UC01 a UC04, as regras agrupadas e os três perfis.

**Kayk:** "Implementamos quatro casos de uso completos: registrar e confirmar a venda, emitir o documento, cancelar o documento e configurar a política e o cenário. Os dois primeiros vão muito além de um cadastro. São dez regras de negócio: regras de **estado**, como a moto que só entra em venda se estiver Disponível; regras de **consistência**, como o chassi de 17 caracteres e o CPF com dígito verificador; e a **política** de imposto com alternativas. Temos três perfis: o vendedor vende, a gerente pode tudo, inclusive cancelar e configurar, e o contador só consulta. A permissão é conferida na camada de serviço, não na tela."

### Slide 5: Arquitetura em camadas (Kayk, 45 s)

**Na tela:** as camadas app, servico, repositorio, persistencia, integracao e modelo.

**Kayk:** "A arquitetura é em camadas, no estilo MVC. Em cima, o pacote **app**: o `Main`, que só monta os objetos, e a tela em JOptionPane, que só recebe comandos e mostra resultados. A tela só conversa com a **`Loja`**, no pacote **servico**, que executa os casos de uso e confere as permissões. A `Loja` depende de **contratos**: os repositórios, a transação e o autorizador, que são interfaces. As implementações ficam em **persistencia**, com o arquivo JSON, e em **integracao**, com o autorizador simulado. Embaixo fica o **modelo**, com as regras do domínio. Tudo chega à `Loja` pelo **construtor**, e é por isso que, nos testes, trocamos o arquivo por um banco em memória sem mexer em nenhuma regra."

### Slide 6: Diagrama de classes (Kayk, 40 s)

**Na tela:** o diagrama resumido com as classes centrais e as multiplicidades.

**Kayk:** "Este é o resumo do diagrama de classes; o completo, com atributos, operações e multiplicidades, está no documento de arquitetura. O centro é este: uma **Venda** tem exatamente uma Moto, um Cliente e um Vendedor; cada venda tem no máximo um **DocumentoFiscal**, e é essa multiplicidade que expressa a regra de não duplicar. O documento usa uma **PoliticaImposto**, que é o Strategy. E a **Loja** tem zero ou muitos observadores. Agora o Abraão vai mostrar isso funcionando."

---

### Slide 7: Máquina de estados (Abraão, 45 s)

**Na tela:** os seis estados e as setas.

**Abraão:** "Obrigado, Kayk. Todo documento passa por esta máquina de estados. Ele nasce em **Rascunho**, já com o imposto calculado, e vai para **Processando** quando é enviado ao autorizador. De lá só existem três saídas: **Autorizado**, **Rejeitado**, ou **Pendente**, quando o autorizador não responde. Pendente e Rejeitado podem ser reenviados; na terceira tentativa sem resposta, o documento vira Rejeitado. Um Autorizado só pode ir para **Cancelado**, e Cancelado é o fim. Qualquer outro caminho o código recusa: está no método `podeIrPara` do enum `EstadoDocumento`, e há teste para as transições proibidas."

### Slide 8: Contrato de integração (Abraão, 40 s)

**Na tela:** a interface `Autorizador` e as três respostas.

**Abraão:** "Para falar com o autorizador, criamos um **contrato**: a interface `Autorizador`, com dois métodos, autorizar e cancelar. A `Loja` só conhece essa interface. A implementação é o `AutorizadorSimulado`, que responde conforme o cenário escolhido: **Sucesso** devolve um protocolo; **Rejeição** devolve um motivo, que é a falha de negócio; **Indisponível** não responde, que é a falha técnica. Cada pedido leva uma chave de idempotência: `VENDA-` mais o código da venda. Se um dia existisse um autorizador real, bastaria escrever outra classe que implementa o contrato, sem mudar a `Loja`."

### Slide 9: Demonstração 1: fluxo principal e repetição (Abraão, 1 min 30 s) **AO VIVO**

**Na tela:** sair dos slides e abrir o sistema com `rodar.bat`.

1. Entrar como **marcos**. **Fala:** "Entro como o Marcos, que é vendedor."
2. Menu **1 Estoque**. **Fala:** "Temos cinco motos disponíveis."
3. Menu **7 Registrar venda**: CG 160 Fan para **Maria Souza**. **Fala:** "Vendo a CG 160 para a Maria. O documento foi **Autorizado**, com protocolo e imposto de R$ 1.599,00, que é a Variante A, 10%. No console, o Observer avisou a cliente por e-mail."
4. Menu **1 Estoque**. **Fala:** "A CG 160 agora está **Vendida**."
5. Menu **8 Pedir de novo a emissão** da venda **V-0001**. **Fala:** "Agora o desafio da duplicidade: peço de novo a emissão da mesma venda. O sistema devolve **o mesmo documento número 1**, sem chamar o autorizador e sem gravar nada. Não existe um segundo documento para essa venda."
6. Menu **4 Detalhes** do documento 1. **Fala:** "Aqui está o histórico: cada mudança de estado, com data, hora e responsável."

### Slide 10: Demonstração 2: violações, perfis e falha do autorizador (Abraão, 1 min 30 s) **AO VIVO**

1. Menu **7**: tentar vender **de novo a CG 160**. **Fala:** "Violação de regra: a CG 160 não está mais disponível, então não entra em venda (RN03)."
2. Menu **13 Trocar usuário** para **fabio** e tentar o menu **7**. **Fala:** "O Fábio é contador e só consulta. O sistema recusa, e a recusa vem da camada de serviço, não da tela (RN10)."
3. Trocar para **sandra**. Menu **11 Configurar**: cenário **Indisponível**. Vender a **Fazer 250** para o **João**. **Fala:** "Agora simulo a falha técnica: o autorizador não responde. O documento fica **Pendente**, e a moto fica Reservada, não Vendida."
4. Menu **11**: cenário **Sucesso**. Menu **9 Reenviar** o documento 2. **Fala:** "O autorizador voltou; eu reenvio e o documento é **Autorizado**."
5. Menu **10 Cancelar** o documento 1 com a justificativa "**erro**". **Fala:** "Cancelar exige justificativa de pelo menos 15 caracteres: recusado." Repetir com "**cliente desistiu da compra**". **Fala:** "Agora cancela: a venda é cancelada e a CG 160 volta ao estoque (RN09). Se eu tentar cancelar de novo, o sistema recusa, porque Cancelado não vai para nenhum estado."

### Slide 11: Persistência e tudo ou nada (Abraão, 1 min) **AO VIVO**

1. Menu **0 Sair**. Abrir de novo com `rodar.bat`, entrar como **sandra**, menu **3 Documentos**. **Fala:** "Fechei o sistema e abri de novo: documentos, estados e estoque continuam aqui. Está tudo neste arquivo, o `dados/emiteja.json`." (mostrar o arquivo no editor)
2. **Fala (apontando o slide):** "E o tudo ou nada: a venda mexe em três informações, a moto, a venda e o documento. O `Banco` faz tudo na memória e grava o arquivo inteiro de uma vez, num arquivo temporário que depois substitui o oficial. Se der erro no meio, ele relê o último estado gravado. O cenário 11 da demonstração de console força uma falha no meio da venda e mostra que a moto continua Disponível."
3. **Opcional, se sobrar tempo:** rodar `demonstracao.bat` e mostrar os cenários 11 e 12.

**Abraão (passa a palavra):** "Agora o Ednaldo explica os padrões de projeto por trás disso."

---

### Slide 12: Strategy (Ednaldo, 1 min)

**Na tela:** `PoliticaImposto` com as três variantes e as alíquotas.

**Ednaldo:** "O primeiro padrão é o **Strategy**, comportamental. O problema: o desafio pedia uma política de cálculo variável, e a gerente quer comparar formas de calcular o imposto. Se colocássemos um `switch` dentro do documento, toda regra nova mexeria na emissão. Então criamos a classe abstrata `PoliticaImposto`: o método `calcular` é fixo e chama `aliquota`, que cada variante implementa. A Variante **A** cobra 10% fixo; a **B** cobra por cilindrada, 8% até 160 cc, 12% até 500 e 18% acima; a **C**, por faixa de preço. A `Loja` só guarda a política ativa. Um detalhe importante: o documento **grava** qual política usou, então trocar a política hoje não muda o imposto de um documento já emitido."

### Slide 13: Observer e Factory Method (Ednaldo, 1 min)

**Na tela:** `ObservadorDocumento` com os dois observadores e os criadores.

**Ednaldo:** "O segundo é o **Observer**, também comportamental. Quando o documento muda de estado, o cliente precisa receber um e-mail e o painel precisa ser atualizado. Em vez de a `Loja` chamar cada um direto, ela tem uma lista de `ObservadorDocumento` e avisa todos **depois de gravar**. Isso é importante: se a operação for desfeita, ninguém recebe aviso falso. O terceiro é o **Factory Method**, de criação. O `Main` precisa cadastrar esses observadores sem saber como cada um é montado. A classe abstrata `CriadorObservador` tem o método `criarObservador`, que é abstrato, e cada subclasse, `CriadorNotificadorCliente` e `CriadorPainel`, sobrescreve e decide o que criar. Não é um `if` escolhendo a classe: quem decide é a subclasse."

### Slide 14: Singleton e Facade (Ednaldo, 40 s)

**Ednaldo:** "O quarto é o **Singleton**: o `PainelDocumentos` mostra a situação atual de cada documento, e deve existir uma única visão, senão duas telas poderiam mostrar estados diferentes. Sabemos o custo: é estado global, então nos testes limpamos o painel antes de cada um, e ele só guarda uma visão; os dados oficiais ficam no banco. O quinto é o **Facade**, estrutural: a `Loja` é a fachada, e a tela não enxerga repositório, autorizador nem observador. Usamos ainda o Null Object, o `NotificadorNulo`, para o cliente sem e-mail, sem precisar de `if` de nulo. Cada padrão tem pelo menos um teste."

### Slide 15: Extensão com Strategy: Variante C (Ednaldo, 50 s)

**Na tela:** o código de `PorFaixaDePreco` e os quadros Acrescentado, Modificado e Reutilizado.

**Ednaldo:** "A extensão que o senhor pediu: adicionar uma nova opção usando um padrão, sem mudar como o resto do sistema usa esse recurso. Criamos a **Variante C**, imposto por faixa de preço: até 20 mil, 6%; até 40 mil, 10%; acima, 14%. **Acrescentamos** uma classe, a `PorFaixaDePreco`, e dois testes, inclusive as fronteiras 20.000,00 e 20.000,01. **Modificamos** uma linha só, no `CatalogoPoliticas`, para ela aparecer no menu. E **reutilizamos** sem mudança a `Loja`, o `DocumentoFiscal`, a persistência e a tela." **(Se der tempo, ao vivo:** menu 11, Variante C, vender a CB 500F: imposto de R$ 6.018,60, que é 14%.)

---

### Slide 16: Testes automatizados (Kayk, 40 s)

**Na tela:** 65, 10, 5, 2/2. Mostrar o terminal com `./mvnw test` já executado.

**Kayk:** "Os testes são em JUnit 5 e rodam com um único comando, `./mvnw test`: 65 execuções, 38 métodos, nenhuma falha, em cerca de um segundo. Cobrimos as dez regras com o caminho válido e a violação. Testamos fronteiras, como 160 e 161 cilindradas, 14 e 15 caracteres na justificativa e o prazo de 24 horas contra 24 horas e um minuto. Testamos a autorização negada e as transições de estado proibidas. Como o relógio é fixo nos testes, o resultado é sempre o mesmo."

### Slide 17: Os dois defeitos intencionais (Kayk, 40 s)

**Kayk:** "Para provar que os testes pegam erro, colocamos dois defeitos de propósito numa cópia. No primeiro, trocamos o 'menor que' por 'menor ou igual' na regra da justificativa: com exatamente 15 caracteres ela passou a ser recusada, e o teste de fronteira falhou na hora. No segundo, tiramos o desfazer da transação no `Banco`: o teste 'falha na gravação desfaz tudo' falhou, porque a moto ficou reservada depois do erro. Restauramos o código e os testes voltaram a passar. Está tudo registrado no relatório de validação."

### Slide 18: A melhoria concreta (Ednaldo, 30 s)

**Ednaldo:** "A melhoria que fizemos durante o desenvolvimento: o número do documento vinha de um contador **estático**, e a Loja contava as motos disponíveis à mão. Ao reiniciar o sistema, o contador voltava a 1 e repetia números, e nos testes um teste atrapalhava o outro. Agora o próximo número é **calculado a partir dos dados gravados**: o maior número salvo mais um. O teste de reinício prova isso: depois de reabrir o arquivo, a próxima venda é a V-0003, e não a V-0001."

### Slide 19: Uso de IA (Abraão, 30 s)

**Abraão:** "Usamos o Claude Code para discutir alternativas, refatorar e revisar a documentação, e registramos três interações: a escolha entre interface e classe abstrata no notificador, a persistência tudo ou nada sem banco de dados, e o erro do contador estático, que virou a melhoria que o Ednaldo mostrou. Toda sugestão foi executada e conferida com os testes e com as regras do documento de requisitos. A responsabilidade pelas decisões é nossa."

### Slide 20: Encerramento (Abraão, 15 s)

**Abraão:** "Resumindo: uma venda gera um único documento simulado, com estados, contrato de integração, política variável, persistência que sobrevive ao reinício e testes que pegam erro. O código, os diagramas e os testes estão no repositório. Obrigado; estamos à disposição para as perguntas."

---

# PARTE C: PERGUNTAS DO PROFESSOR

## C1. Perguntas prováveis com resposta

**Sobre o desafio e o escopo**

1. **"Qual a relação entre a nota e a venda?"** A venda é a origem: cada venda confirmada gera exatamente um documento (multiplicidade 1 para 0..1). O resultado volta: Autorizado deixa a moto Vendida; Cancelado cancela a venda e devolve a moto como Disponível.
2. **"Como impedem a emissão duplicada?"** De dois jeitos. No EmiteJá: `Loja.solicitarEmissao()` procura o documento pelo código da venda (`buscarPorVenda`) e devolve o existente, sem transação e sem chamar o autorizador. No contrato: cada pedido leva a chave `VENDA-<código>`, e o simulador devolve a mesma resposta para a mesma chave. O teste `repeticaoNaoDuplicaEfeito` conta as chamadas ao autorizador e as gravações: não mudam.
3. **"E se clicar duas vezes em vender a mesma moto?"** A segunda venda é recusada pela RN03: `moto.reservar()` só aceita moto Disponível, e depois da primeira ela está Reservada ou Vendida.
4. **"Qual a diferença entre Rejeitado e Pendente?"** Rejeitado: o autorizador respondeu "não" (falha de negócio, com motivo). Pendente: o autorizador não respondeu (falha técnica). Os dois podem ser reenviados; o Pendente vira Rejeitado na 3ª tentativa sem resposta.
5. **"Onde está o contrato de integração?"** `integracao/Autorizador.java` (interface com `autorizar` e `cancelar`), `RequisicaoAutorizacao` (o pedido, com a chave de idempotência) e `RespostaAutorizador` (status, protocolo e motivo).
6. **"Por que a política é 'explicitamente didática'?"** As alíquotas foram inventadas para o trabalho e estão declaradas como didáticas; não é o cálculo real de ICMS ou IPI.

**Sobre arquitetura**

7. **"Onde a permissão é verificada?"** Na camada de serviço: a primeira linha de cada método de escrita da `Loja` é `ControleDeAcesso.exigir(usuario, Permissao.X)`. Mesmo com outra tela, a regra continua valendo.
8. **"Por que o Main não tem regra?"** Ele só cria os objetos e os liga: monta o `BancoArquivo`, o `AutorizadorSimulado` e o relógio, passa tudo para `new Loja(...)`, cadastra os observadores pelos criadores e abre a tela.
9. **"Como trocam a persistência nos testes?"** Tudo entra pelo construtor da `Loja`. Nos testes, a classe `Ambiente` passa `BancoMemoria` e `RelogioAjustavel` no lugar de `BancoArquivo` e do relógio real.
10. **"Por que um tipo `Dinheiro`?"** Para não usar `double` com dinheiro (erro de arredondamento). `Dinheiro` usa `BigDecimal` com 2 casas.

**Sobre persistência**

11. **"Mostre o tudo ou nada."** `persistencia/Banco.executar()`: executa a operação; se der certo, `gravar(montarConteudo())`; se der erro, `carregar()` relê o arquivo e relança o erro. `BancoArquivo.gravar()` escreve em `.tmp` e troca com `ATOMIC_MOVE`. Teste: `falhaNaGravacaoDesfazTudo`.
12. **"E se o programa cair no meio da gravação?"** O arquivo oficial só é trocado depois que o temporário foi escrito inteiro. Se cair antes, continua o arquivo anterior.
13. **"Por que não usaram banco de dados?"** As orientações aceitam JSON. Escolhemos arquivo para rodar só com o JDK, offline, e para o arquivo ser legível (ADR-02). A desvantagem é regravar o arquivo inteiro a cada operação, irrelevante para o volume de uma revenda.

**Sobre padrões**

14. **"Isso é mesmo Factory Method?"** Sim: a criação é delegada a um método **sobrescrevível**, `criarObservador()`, abstrato em `CriadorObservador` e implementado por cada subclasse. O passo de registrar na Loja é comum e chama o método de fábrica.
15. **"Por que Singleton? Não atrapalha os testes?"** Atrapalha um pouco, e por isso justificamos: uma visão única do painel evita telas com estados diferentes; nos testes chamamos `PainelDocumentos.limpar()`; os dados oficiais não ficam no Singleton. A alternativa mais testável (passar o painel por construtor) está registrada no ADR-03.
16. **"Qual padrão foi usado na extensão e o que mudou?"** Strategy. Acrescentada: `PorFaixaDePreco`. Modificada: uma linha em `CatalogoPoliticas`. Reutilizado: todo o resto.

**Sobre testes**

17. **"Por que 65 e não 38?"** Os testes parametrizados rodam uma vez por partição.
18. **"Como testam o prazo de 24 horas sem esperar 24 horas?"** Com o `RelogioAjustavel`: o teste avança o relógio para 24 h e para 24 h + 1 min.
19. **"Mostre um teste e explique."** Bom exemplo: `LojaTest.repeticaoNaoDuplicaEfeito`: vende, guarda o número de chamadas ao autorizador e de gravações, pede a emissão de novo e confere que o documento é o mesmo e que os contadores não mudaram.

**Pontos fracos (melhor nós sabermos antes que ele ache):**

20. **"E se a venda for rejeitada, a moto fica presa?"** Fica Reservada enquanto o documento está Rejeitado, porque a regra é corrigir e **reenviar o mesmo documento** (RN07). Não implementamos o cancelamento de uma venda rejeitada; seria a próxima melhoria (nova transição Rejeitado para Cancelado, cancelando a venda e chamando `moto.liberar()`).
21. **"Não tem senha?"** Não; a RNF05 (login com senha) ficou fora desta entrega e está declarada nas limitações. A autorização por perfil está implementada.
22. **"A política ativa volta ao padrão quando reinicia?"** Sim, está nas limitações. Os documentos já emitidos guardam a política usada, então nada emitido muda.

## C2. Pequenas alterações que ele pode pedir (treinar sem IA)

| Pedido | Onde mexer | Teste a ajustar ou criar |
|---|---|---|
| "Mude a justificativa mínima para 20 caracteres" | `TAMANHO_MINIMO_JUSTIFICATIVA = 15` em `DocumentoFiscal` | fronteira da RN08 passa a ser 19/20 |
| "Mude o prazo de cancelamento para 48 horas" | `PRAZO_CANCELAMENTO = Duration.ofHours(24)` em `DocumentoFiscal` | teste de prazo: 48 h / 48 h + 1 min |
| "Mude o limite de tentativas para 5" | `MAX_TENTATIVAS = 3` em `DocumentoFiscal` | teste da 3ª tentativa passa a ser da 5ª |
| "Crie uma Variante D: 5% fixo" | nova classe `extends PoliticaImposto` com `aliquota()` devolvendo `0.05`; uma linha em `CatalogoPoliticas` | teste: CG 160 com D = R$ 799,50 |
| "Permita que o contador reenvie documento" | `Perfil.CONTADOR`: incluir `Permissao.REENVIAR` | ajustar `autorizacaoNegadaNaCamadaDeServico` |
| "Faça a moto da venda rejeitada voltar ao estoque" | `EstadoDocumento.podeIrPara()`: permitir Rejeitado para Cancelado; na `Loja`, cancelar a venda e `moto.liberar()` na mesma transação | teste: rejeita, cancela, moto Disponível |
| "Adicione mais um observador (ex.: log)" | nova classe `implements ObservadorDocumento` + novo criador `extends CriadorObservador`; registrar no `Main` | teste no estilo de `PadroesTest` |

**Como responder a uma alteração:** (1) dizer qual regra muda; (2) abrir a classe e o método; (3) mudar; (4) mostrar o teste que vai falhar e ajustá-lo; (5) rodar `./mvnw test`.

## C3. A pergunta que nós fazemos para outra equipe

O professor exige que cada equipe faça pelo menos uma pergunta técnica. Tenham estas prontas:
- "Como vocês garantem que repetir a confirmação não duplica o efeito? Há teste para isso?"
- "Qual operação de vocês é tudo ou nada, e o que acontece se der erro no meio?"
- "Onde a permissão do perfil é verificada: na tela ou no serviço?"
- "Na extensão, quais classes vocês tiveram que modificar?"
