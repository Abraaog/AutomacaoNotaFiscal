# Documento de Arquitetura: EmiteJá

**Projeto:** Automação de Emissão de Nota Fiscal e Gestão de Venda de Motos (Grupo 04, APS 2026.2)
**Linguagem:** Java 17 (testado com OpenJDK 17.0.21) | **Build e testes:** Maven 3.9.9 pelo Maven Wrapper, JUnit 5.11.3
**Persistência:** arquivo JSON (`dados/emiteja.json`), sem biblioteca externa

## 1. Visão geral

O EmiteJá registra a venda de uma moto e, na mesma operação, emite um documento fiscal **simulado** para ela. O documento é enviado a um autorizador por um contrato de integração (`Autorizador`), passa por estados de processamento e não pode ser emitido duas vezes para a mesma venda. Nenhum documento tem valor fiscal.

**Escopo adotado:** a venda é a origem do documento. Toda venda confirmada gera exatamente um documento, e o resultado da emissão volta para a venda e para o estoque: autorizado, a moto fica Vendida; cancelado, a venda é cancelada e a moto volta a Disponível.

## 2. Camadas e pacotes

```
src/emiteja/
├── modelo/        DOMÍNIO: entidades, objetos de valor, estados e invariantes
├── servico/       APLICAÇÃO: casos de uso, autorização e coordenação (Loja = Facade)
├── repositorio/   CONTRATOS de armazenamento (interfaces) e Transacao
├── persistencia/  IMPLEMENTAÇÃO do armazenamento em JSON (Banco, BancoArquivo, BancoMemoria)
├── integracao/    CONTRATO com o autorizador (Autorizador) e o simulador
├── observer/      ObservadorDocumento e NotificadorCliente (padrão Observer)
├── notificacao/   Notificador (interface), NotificadorEmail, NotificadorNulo (Null Object)
├── singleton/     PainelDocumentos (Singleton)
├── factory/       CriadorObservador e criadores concretos (Factory Method)
├── util/          RelogioAjustavel (relógio controlável para testes e demonstração)
└── app/           CONTROLLER e VIEW: Main (monta tudo), TelaVenda (JOptionPane), Demonstracao (console)
```

| Camada | Responsabilidade | Pode depender de |
|---|---|---|
| `modelo` | Regras que valem sempre: chassi (RN04), CPF/CNPJ (RN05), máquina de estados do documento, justificativa e prazo (RN08), devolução da moto (RN09) | nada fora do próprio pacote |
| `servico` | Executar cada caso de uso, conferir a permissão do perfil, abrir a transação e avisar os observadores | `modelo`, `repositorio` (interfaces), `integracao` (interface), `observer` |
| `repositorio` | Dizer **o que** se guarda e busca, sem dizer **como** | `modelo` |
| `persistencia` | Decidir **como** guardar: JSON em arquivo com gravação atômica | `repositorio`, `modelo` |
| `integracao` | Contrato com o autorizador e a versão simulada | `modelo` |
| `app` | Receber comandos, mostrar resultados e montar os objetos | `servico`, e só o `Main` conhece `persistencia` |

**Regras de dependência respeitadas:**

- A tela (`TelaVenda`) só fala com `Loja` e `ConfiguracaoSimulador`. Ela não importa nada de `persistencia` nem de `repositorio`.
- O `Main` só cria os objetos e os liga: `new Loja(banco, banco, banco, banco, autorizador, relogio)`. Não tem regra de negócio.
- A `Loja` recebe tudo pelo construtor. Nos testes, `BancoArquivo` vira `BancoMemoria` e o relógio real vira `RelogioAjustavel`, sem mudar uma linha do domínio ou do serviço.

## 3. Fluxo de uma venda entre as camadas (UC01 + UC02)

```mermaid
sequenceDiagram
    actor V as Vendedor
    participant T as TelaVenda (view)
    participant L as Loja (serviço)
    participant B as Banco (Transacao + repositórios)
    participant D as Venda / DocumentoFiscal (domínio)
    participant A as Autorizador (integração)
    participant O as Observadores

    V->>T: escolhe moto, cliente e pagamento
    T->>L: vender(usuario, chassi, cpf, forma)
    L->>L: ControleDeAcesso.exigir(VENDER)
    L->>B: executar(operação)  [tudo ou nada]
    B->>D: new Venda(...) reserva a moto (RN03)
    B->>D: new DocumentoFiscal(...) calcula o imposto (RN06)
    L->>A: autorizar(requisicao com chave de idempotência)
    A-->>L: AUTORIZADO / REJEITADO / INDISPONIVEL
    L->>D: autorizar / rejeitar / registrarIndisponibilidade
    B->>B: grava o JSON inteiro (arquivo .tmp + move atômico)
    L->>O: documentoAtualizado(doc)  [só depois de gravar]
    L-->>T: DocumentoFiscal
```

Se qualquer passo dentro de `executar` lançar exceção (moto indisponível, cliente inexistente, falha de gravação), o `Banco` descarta a memória e recarrega o último estado gravado. Os observadores não são avisados.

## 4. Persistência e integridade

- **Arquivo único:** motos, clientes e documentos (com a venda dentro) ficam em `dados/emiteja.json`. Uma operação que muda várias informações (moto + venda + documento) vira **uma** gravação.
- **Gravação protegida:** `BancoArquivo.gravar()` escreve em `emiteja.json.tmp` e depois faz `Files.move(..., ATOMIC_MOVE)`. Se o programa cair no meio, o arquivo oficial continua com a versão anterior inteira.
- **Desfazer na memória:** em caso de erro, `Banco.executar()` chama `carregar()`, que relê o último conteúdo gravado.
- **Identificadores únicos:** chassi (moto), CPF/CNPJ só com dígitos (cliente) e número do documento. O número e o código da venda (`V-0001`) são calculados a partir dos dados gravados, então continuam certos depois de reiniciar.
- **Referências:** venda com moto ou cliente inexistente é recusada. Ao ler o arquivo, uma venda que aponta para moto ou cliente que não existe gera `FalhaDePersistencia`, em vez de abrir dados pela metade.
- **Repetição sem efeito duplicado:** `solicitarEmissao()` devolve o documento já existente sem chamar o autorizador nem gravar. Cancelar duas vezes é transição proibida, então a moto não volta duas vezes. O simulador também é idempotente pela chave `VENDA-<código>`.
- **Voltar ao estado inicial:** apagar `dados/` (ou rodar `resetar.bat`). Na próxima execução, `DadosDemonstracao` recria 5 motos e 3 clientes fictícios.

## 5. Padrões de projeto

São quatro padrões GoF obrigatórios, de três categorias: dois de criação (Factory Method e Singleton) e dois de comportamento (Strategy e Observer). Também aparecem Facade (estrutural), Template Method e Null Object.

### 5.1 Strategy (comportamental): política de imposto

| Item | Descrição |
|---|---|
| Problema | A gerente quer comparar formas de calcular o imposto antes de padronizar uma. O cálculo não pode ficar preso dentro da emissão. |
| Alternativa considerada | Um `switch` sobre o nome da política dentro de `DocumentoFiscal`. Rejeitada: cada nova regra mexeria na emissão. |
| Participantes | `PoliticaImposto` (estratégia abstrata), `AliquotaUnica` (A), `PorCilindrada` (B), `PorFaixaDePreco` (C, extensão); contexto: `Loja.politicaAtiva` e `DocumentoFiscal` |
| Onde | `modelo/PoliticaImposto.java` (`calcular()` final, `aliquota()` abstrato), `Loja.trocarPolitica()` |
| Benefício | Trocar a política é trocar um objeto. A Variante C entrou sem mudar Loja, DocumentoFiscal nem persistência. |
| Testes | `RegrasDoModeloTest.politicaA...`, `politicaBRespeitaAsFronteirasDeCilindrada`, `politicaCRespeitaAsFronteirasDePreco`, `LojaTest.rn06PoliticaGravadaNoDocumento` |

### 5.2 Observer (comportamental): avisos de mudança de estado

| Item | Descrição |
|---|---|
| Problema | Quando um documento muda de estado, o cliente precisa ser avisado e o painel precisa ser atualizado. A Loja não deveria conhecer cada interessado. |
| Alternativa considerada | Chamar `email.enviar()` e `painel.atualizar()` direto na Loja. Rejeitada: cada novo interessado mudaria a Loja. |
| Participantes | `ObservadorDocumento` (interface), `NotificadorCliente`, `PainelDocumentos`; sujeito: `Loja` (`cadastrarObservador`, `avisarObservadores`) |
| Onde | `observer/`, `servico/Loja.java` |
| Benefício | Novos interessados entram sem mexer na Loja. Os avisos saem **depois** da gravação, então uma operação desfeita não gera aviso falso. |
| Teste | `PadroesTest.observerSoRecebeOQueFoiGravado` |

### 5.3 Factory Method (criação): criadores de observadores

| Item | Descrição |
|---|---|
| Problema | O `Main` precisa cadastrar observadores sem depender de como cada um é montado (com e-mail, ou a instância única do painel). |
| Alternativa considerada | Um método estático com `if/else` escolhendo a classe. Rejeitado pelo próprio enunciado: seleção estática não é Factory Method. |
| Participantes | `CriadorObservador` (criador abstrato, com `criarObservador()` **abstrato e sobrescrito** e `cadastrarNaLoja()` fixo), `CriadorNotificadorCliente`, `CriadorPainel` |
| Onde | `factory/` |
| Benefício | O passo comum (cadastrar na Loja) fica num lugar só; cada subclasse decide o que criar. |
| Teste | `PadroesTest.factoryMethodDelegaACriacao` |

### 5.4 Singleton (criação): painel de documentos

| Item | Descrição |
|---|---|
| Problema | O painel mostra a situação atual de cada documento. Se houvesse duas instâncias, uma tela poderia mostrar estado diferente da outra. |
| Alternativa considerada | Passar o painel por construtor para quem precisa. É a opção mais testável; ficou registrada no ADR-03 como evolução possível. |
| Participantes | `PainelDocumentos` (construtor privado, `getInstancia()`) |
| Efeitos em dependências e testes | Estado global: os testes chamam `limpar()` no `@BeforeEach`. O painel só guarda uma visão; os dados oficiais continuam no `Banco`. Ao iniciar, o `Main` reconstrói o painel a partir dos documentos gravados. |
| Teste | `PadroesTest.singletonMantemUmaLinhaPorDocumento` |

### 5.5 Outros padrões presentes

- **Facade:** `Loja` esconde repositórios, transação, autorizador e observadores da tela.
- **Template Method:** `PoliticaImposto.calcular()` (passo fixo) chama `aliquota()` (passo variável); `Banco.executar()` e `carregar()` usam `ler()` e `gravar()`, definidos em `BancoArquivo` e `BancoMemoria`.
- **Null Object:** `NotificadorNulo` substitui o canal quando o cliente não tem e-mail, sem `if (email == null)` espalhado. Teste: `PadroesTest.nullObjectEvitaTesteDeNulo`.

## 6. Extensão demonstrável (Strategy)

**Nova opção:** Variante C, imposto por faixa de preço (até R$ 20.000,00: 6%; até R$ 40.000,00: 10%; acima: 14%). Commit `feat: extensão com Strategy...`.

| Tipo | Código |
|---|---|
| Acrescentado | `modelo/PorFaixaDePreco.java`; testes `politicaCRespeitaAsFronteirasDePreco` e `politicaCEntraPeloCatalogoEFuncionaNaVenda` |
| Modificado | uma linha em `CatalogoPoliticas.todas()`, para a opção aparecer no menu 11 |
| Reutilizado sem mudança | `PoliticaImposto.calcular()`, `Loja.vender()`, `DocumentoFiscal` (grava nome e valor da política), `Banco` (persiste o texto da política), `TelaVenda` |

**Como mostrar:** entrar como `sandra`, menu 11, escolher a Variante C, vender a CG 160 (R$ 15.990,00) e ver o imposto de R$ 959,40 [Variante C].

## 7. Diagrama de classes

Atributos e operações principais. Visibilidade: `+` público, `-` privado, `#` protegido. Construtores de restauração e getters simples foram omitidos para a leitura ficar mais fácil.

```mermaid
classDiagram
    direction LR

    namespace app {
        class Main
        class TelaVenda {
            -Loja loja
            -ConfiguracaoSimulador simulador
            -Usuario usuarioAtual
            +abrir()
        }
    }

    namespace servico {
        class Loja {
            <<Facade>>
            -PoliticaImposto politicaAtiva
            -List~ObservadorDocumento~ observadores
            +cadastrarMoto(Usuario, Moto) Moto
            +cadastrarCliente(Usuario, Cliente) Cliente
            +vender(Usuario, String chassi, String doc, FormaPagamento) DocumentoFiscal
            +solicitarEmissao(Usuario, String codigoVenda) DocumentoFiscal
            +reenviar(Usuario, int numero) DocumentoFiscal
            +cancelar(Usuario, int numero, String justificativa) DocumentoFiscal
            +trocarPolitica(Usuario, PoliticaImposto)
            +cadastrarObservador(ObservadorDocumento)
            -avisarObservadores(DocumentoFiscal)
        }
        class ConfiguracaoSimulador {
            +trocarCenario(Usuario, Cenario)
        }
        class ControleDeAcesso {
            +exigir(Usuario, Permissao)$
        }
    }

    namespace repositorio {
        class RepositorioMotos {
            <<interface>>
            +salvar(Moto)
            +buscarMoto(String) Optional~Moto~
        }
        class RepositorioClientes {
            <<interface>>
            +salvar(Cliente)
            +buscarCliente(String) Optional~Cliente~
        }
        class RepositorioDocumentos {
            <<interface>>
            +salvar(DocumentoFiscal)
            +buscarPorVenda(String) Optional~DocumentoFiscal~
        }
        class Transacao {
            <<interface>>
            +executar(Supplier~T~) T
        }
    }

    namespace persistencia {
        class Banco {
            <<abstract>>
            #ler() String
            #gravar(String)
            #carregar()
            +executar(Supplier~T~) T
        }
        class BancoArquivo {
            -Path arquivo
        }
        class BancoMemoria
    }

    namespace integracao {
        class Autorizador {
            <<interface>>
            +autorizar(RequisicaoAutorizacao) RespostaAutorizador
            +cancelar(String protocolo, String justificativa) RespostaAutorizador
        }
        class AutorizadorSimulado {
            -Cenario cenario
            -Map autorizados
        }
    }

    namespace modelo {
        class Pessoa {
            <<abstract>>
            #String nome
            +getIdentificacao()* String
        }
        class Cliente {
            -String documento
            -String email
        }
        class Usuario {
            -String login
            -Perfil perfil
            +pode(Permissao) boolean
        }
        class Moto {
            -String chassi
            -int cilindrada
            -Dinheiro preco
            -SituacaoMoto situacao
            +reservar()
            +marcarVendida()
            +liberar()
        }
        class Venda {
            -String codigo
            -Dinheiro valor
            -SituacaoVenda situacao
            +cancelar()
        }
        class DocumentoFiscal {
            -int numero
            -Dinheiro valorImposto
            -EstadoDocumento estado
            -int tentativas
            +iniciarEnvio(LocalDateTime, String)
            +autorizar(String, LocalDateTime, String)
            +registrarIndisponibilidade(LocalDateTime, String)
            +validarCancelamento(String, LocalDateTime)
            +cancelar(String, LocalDateTime, String)
        }
        class EstadoDocumento {
            <<enumeration>>
            RASCUNHO PROCESSANDO AUTORIZADO REJEITADO PENDENTE CANCELADO
            +podeIrPara(EstadoDocumento) boolean
        }
        class PoliticaImposto {
            <<abstract, Strategy>>
            +calcular(Moto, Dinheiro) Dinheiro
            +aliquota(Moto, Dinheiro)* BigDecimal
        }
        class AliquotaUnica
        class PorCilindrada
        class PorFaixaDePreco
        class Dinheiro {
            <<record>>
            +BigDecimal valor
        }
    }

    namespace padroes {
        class ObservadorDocumento {
            <<interface, Observer>>
            +documentoAtualizado(DocumentoFiscal)
        }
        class NotificadorCliente
        class PainelDocumentos {
            <<Singleton>>
            -PainelDocumentos instancia$
            +getInstancia()$ PainelDocumentos
        }
        class Notificador {
            <<interface>>
            +enviar(String, String)
        }
        class NotificadorEmail
        class NotificadorNulo {
            <<Null Object>>
        }
        class CriadorObservador {
            <<abstract, Factory Method>>
            +criarObservador()* ObservadorDocumento
            +cadastrarNaLoja(Loja)
        }
        class CriadorNotificadorCliente
        class CriadorPainel
    }

    Main ..> TelaVenda
    Main ..> BancoArquivo
    TelaVenda --> Loja
    TelaVenda --> ConfiguracaoSimulador
    Loja --> RepositorioMotos
    Loja --> RepositorioClientes
    Loja --> RepositorioDocumentos
    Loja --> Transacao
    Loja --> Autorizador
    Loja --> "1" PoliticaImposto : politicaAtiva
    Loja o--> "0..*" ObservadorDocumento
    Loja ..> ControleDeAcesso
    ConfiguracaoSimulador --> AutorizadorSimulado
    Banco ..|> RepositorioMotos
    Banco ..|> RepositorioClientes
    Banco ..|> RepositorioDocumentos
    Banco ..|> Transacao
    BancoArquivo --|> Banco
    BancoMemoria --|> Banco
    AutorizadorSimulado ..|> Autorizador
    Cliente --|> Pessoa
    Usuario --|> Pessoa
    Venda --> "1" Moto
    Venda --> "1" Cliente
    Venda --> "1" Usuario : vendedor
    DocumentoFiscal --> "1" Venda
    DocumentoFiscal --> EstadoDocumento
    AliquotaUnica --|> PoliticaImposto
    PorCilindrada --|> PoliticaImposto
    PorFaixaDePreco --|> PoliticaImposto
    NotificadorCliente ..|> ObservadorDocumento
    PainelDocumentos ..|> ObservadorDocumento
    NotificadorCliente --> Notificador
    NotificadorEmail ..|> Notificador
    NotificadorNulo ..|> Notificador
    CriadorNotificadorCliente --|> CriadorObservador
    CriadorPainel --|> CriadorObservador
    CriadorObservador ..> Loja
```

**Multiplicidades principais:** uma `Venda` tem exatamente 1 moto, 1 cliente e 1 vendedor. Um `DocumentoFiscal` pertence a exatamente 1 venda, e cada venda tem no máximo 1 documento (RN01). A `Loja` tem 1 política ativa e de 0 a muitos observadores.

## 8. Limitações conhecidas

- Não há senha: o usuário escolhe o perfil ao entrar (RNF05 do documento de requisitos fica fora desta entrega). A autorização por perfil é verificada na camada de serviço.
- A política ativa e o cenário do simulador voltam ao padrão (Variante A e Sucesso) quando o sistema reinicia. Os documentos guardam a política usada, então nada já emitido muda.
- O reenvio automático com intervalo de 1 minuto (RN07) é feito pelo comando "Reenviar"; não há agendador.
- O simulador guarda as autorizações idempotentes só na memória. Depois de reiniciar, a proteção contra duplicidade continua garantida pelo EmiteJá, que consulta o documento gravado.
- A interface é por janelas JOptionPane (permitido pelas orientações).
