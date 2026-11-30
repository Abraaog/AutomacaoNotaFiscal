# Registros de Decisão Arquitetural (ADR): EmiteJá

## ADR-01: Arquitetura em camadas com contratos injetados pelo construtor

**Contexto.** Até a parcial 2, a classe `Loja` guardava as listas em memória, criava o `DocumentoFiscal` com um contador estático e tinha a regra de perfil escrita como texto (`perfil.equals("Gerente")`) dentro da `Venda`. Não havia como trocar o armazenamento nem testar a Loja sem repetir dados.

**Opções avaliadas.**
1. Manter tudo na `Loja` e só acrescentar leitura e gravação de arquivo nela.
2. MVC com camadas: modelo, serviço, contratos de repositório, implementação da persistência e tela, com as dependências passadas pelo construtor.
3. Um framework de injeção de dependência (Spring).

**Decisão.** Opção 2. A `Loja` (serviço) recebe `RepositorioMotos`, `RepositorioClientes`, `RepositorioDocumentos`, `Transacao`, `Autorizador` e `Clock` pelo construtor. O `Main` é o único lugar que conhece `BancoArquivo`. A permissão virou `Perfil`/`Permissao` (enums) e é conferida em `ControleDeAcesso`, na camada de serviço.

**Consequências.** (+) Os testes trocam o arquivo por `BancoMemoria` e o relógio por `RelogioAjustavel` sem mudar o código de produção. (+) A tela não enxerga a persistência. (-) O construtor da `Loja` tem seis parâmetros; aceitamos isso para deixar as dependências explícitas. A opção 3 seria exagero para um sistema deste tamanho e esconderia a ligação que queremos mostrar.

**Evidência.** `src/emiteja/servico/Loja.java` (construtor), `src/emiteja/app/Main.java`, `teste/emiteja/apoio/Ambiente.java`; teste `LojaTest.autorizacaoNegadaNaCamadaDeServico`.

## ADR-02: Persistência em um único arquivo JSON com gravação atômica

**Contexto.** As orientações exigem persistência real, reinício sem perda e tudo ou nada em uma operação que mude várias informações. A venda mexe em três coisas ao mesmo tempo: a situação da moto, a venda e o documento.

**Opções avaliadas.**
1. SQLite com transação do banco: precisa de driver externo (biblioteca nativa) e de SQL.
2. Vários arquivos CSV (um por entidade): uma venda gravaria três arquivos, e uma falha entre eles deixaria dados pela metade.
3. Um único arquivo JSON com o estado inteiro, gravado num temporário e trocado por move atômico; em caso de erro, a memória é recarregada do arquivo.

**Decisão.** Opção 3, sem biblioteca: um leitor e escritor JSON mínimo (`Json`) e um conversor (`ConversorJson`). A classe abstrata `Banco` implementa os contratos e o tudo ou nada; `BancoArquivo` grava em disco e `BancoMemoria` serve aos testes.

**Consequências.** (+) Cada operação é uma única gravação: ou o arquivo novo entra inteiro, ou fica o anterior. (+) Roda só com o JDK, inclusive offline. (+) O arquivo é legível para mostrar na apresentação. (-) O arquivo inteiro é regravado a cada operação; para o volume de uma revenda, isso é irrelevante. (-) Não há acesso concorrente por vários programas ao mesmo tempo.

**Evidência.** `src/emiteja/persistencia/Banco.java` (`executar`, `carregar`) e `BancoArquivo.java` (`gravar`); testes `PersistenciaTest.dadosSobrevivemAoReinicio`, `falhaNaGravacaoDesfazTudo` e `regraVioladaNaoAlteraArquivo`; cenários 11 e 12 da `Demonstracao`.

## ADR-03: Padrões de projeto aplicados e o uso do Singleton

**Contexto.** O sistema precisa variar o cálculo do imposto, avisar interessados quando o documento muda e montar esses interessados sem acoplar o `Main` às classes concretas. O enunciado pede ao menos quatro padrões GoF de duas categorias e justificativa para o Singleton.

**Opções avaliadas.** (a) `switch` de políticas dentro do documento; (b) chamadas diretas da Loja para e-mail e painel; (c) Strategy, Observer, Factory Method e Singleton; (d) para o painel, passar uma instância comum por construtor em vez de Singleton.

**Decisão.** Opção (c). Strategy para o imposto, Observer para os avisos, Factory Method (`CriadorObservador.criarObservador()`, abstrato e sobrescrito) para criar os observadores e Singleton para o painel, que precisa ser uma visão única do estado dos documentos.

**Consequências.** (+) A extensão Variante C entrou com uma classe nova e uma linha no catálogo. (+) Os avisos saem só depois de gravar. (-) O Singleton é estado global: os testes precisam chamar `PainelDocumentos.limpar()`, e o painel não pode ser trocado por outro nos testes. Por isso ele guarda só uma visão; os dados oficiais ficam no `Banco`. Se o sistema crescer, a opção (d) é o caminho.

**Evidência.** `modelo/PoliticaImposto.java`, `observer/`, `factory/`, `singleton/PainelDocumentos.java`; testes em `teste/emiteja/padroes/PadroesTest.java` e `RegrasDoModeloTest.politica*`.

## ADR-04: Estratégia de testes e integridade (JUnit 5, fronteiras e idempotência)

**Contexto.** A versão anterior tinha um mini framework de testes próprio (`SuiteDeTeste`), sem Maven nem JUnit. As orientações pedem JUnit executável por um comando, 12 ou mais cenários, fronteiras de duas regras, autorização negada, transição proibida e um teste de repetição sem efeito duplicado.

**Opções avaliadas.** (1) Manter a suíte própria; (2) JUnit 5 com Maven Wrapper; (3) JUnit 5 com Gradle.

**Decisão.** Opção 2. O `mvnw` baixa o Maven 3.9.9 sozinho, então ninguém precisa instalar nada além do JDK. Os testes ficam por camada (`modelo`, `servico`, `persistencia`, `padroes`) e usam `Ambiente` (banco em memória, autorizador simulado e relógio fixo), o que deixa cada cenário reproduzível. A repetição é verificada contando chamadas ao autorizador e gravações no banco.

**Consequências.** (+) `./mvnw test` roda 65 testes em cerca de 1 segundo. (+) Fronteiras cobertas: cilindrada 160/161 e 500/501, preço 20.000,00/20.000,01, justificativa 14/15, prazo 24h/24h+1min e 3ª tentativa. (-) A primeira execução precisa de internet para baixar o Maven e o JUnit.

**Evidência.** `pom.xml`, `teste/`; relatório em `docs/relatorio-de-validacao.md`, com os dois defeitos intencionais detectados.
