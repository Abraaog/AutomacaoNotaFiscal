# Declaração e Registro de Uso de Inteligência Artificial: EmiteJá

## Ferramentas e atividades

| Ferramenta | Atividades |
|---|---|
| Claude Code (Anthropic) | discussão dos requisitos das orientações da Unidade III; proposta da arquitetura em camadas e da persistência em JSON; refatoração do código da parcial 2; escrita de testes JUnit; rascunho dos documentos (arquitetura, ADRs, matriz, relatório) |

A equipe revisou as sugestões, executou os testes e conferiu cada regra contra o documento de requisitos. A responsabilidade pelas decisões e pela explicação do código é dos integrantes.

## Três interações importantes

### 1. Notificador: classe abstrata ou interface?

**Pergunta da equipe:** por que `Notificador` estava como classe abstrata e não como interface?

**Resposta e decisão:** a classe não tinha atributo, construtor nem método concreto, só um contrato (`enviar`). Classe abstrata faz sentido quando há estado ou comportamento comum, como em `Pessoa` (guarda e valida o nome) e `PoliticaImposto` (método `calcular()` fixo). A equipe concordou e `Notificador` virou interface, igual a `ObservadorDocumento`. O comportamento não mudou e os testes do Null Object continuaram passando.

**O que aprendemos:** interface para contrato; classe abstrata quando há algo a herdar.

### 2. Persistência com tudo ou nada sem banco de dados

**Pedido:** atender a exigência de persistência real e de operação tudo ou nada.

**Proposta avaliada:** SQLite (precisa de driver), vários CSV (risco de gravação parcial) ou um único JSON com arquivo temporário e move atômico. A equipe escolheu o JSON único (ADR-02) porque roda só com o JDK e uma venda vira uma única gravação.

**Verificação feita pela equipe:** o teste `falhaNaGravacaoDesfazTudo` simula erro de disco; comentar o `carregar()` em `Banco.executar()` fez o teste falhar, o que mostrou que ele realmente detecta atualização parcial.

### 3. Erro encontrado: contador estático do número do documento

**Situação:** ao planejar a persistência, a revisão apontou que `DocumentoFiscal` usava `private static int proximoNumero`. Depois de reiniciar, a numeração voltaria a 1 e repetiria números já gravados.

**Decisão:** a numeração passou a ser calculada pela `Loja` a partir dos documentos gravados (maior número + 1). A contagem de motos disponíveis, que era outro contador manual, passou a ser derivada do estoque.

**Verificação:** `PersistenciaTest.dadosSobrevivemAoReinicio` reabre o arquivo e confere que a próxima venda continua a sequência. É a melhoria concreta descrita no relatório de validação.

## Cuidados adotados

- Os testes gerados foram confrontados com o documento de requisitos (RN01 a RN10), e não só com o código.
- Foram introduzidos dois defeitos de propósito para conferir que os testes falham quando a regra quebra.
- Nada foi aceito sem rodar `./mvnw test` e o roteiro `demonstracao.bat`.
