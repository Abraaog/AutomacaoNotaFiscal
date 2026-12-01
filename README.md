# EmiteJá: Automação de Emissão de Nota Fiscal e Gestão de Venda de Motos

**UNIVERSIDADE FEDERAL DA PARAÍBA, CAMPUS IV**
**CENTRO DE CIÊNCIAS APLICADAS E EDUCAÇÃO, DEPARTAMENTO DE CIÊNCIAS EXATAS**
**ANÁLISE E PROJETO DE SISTEMAS, 2026.2, Prof. Dr. Dorgival Netto**
**Grupo 04**

## Objetivo

O **EmiteJá** é um sistema em Java para revendas de motos que une o controle de estoque e de vendas à emissão do documento fiscal da venda. Ao confirmar a venda de uma moto, o sistema gera o documento, envia a um autorizador por um contrato de integração, acompanha os estados de processamento e impede que a mesma venda gere dois documentos.

A emissão é **simulada**: nenhum documento tem valor fiscal e nenhum serviço governamental é acessado. O cliente é fictício: a Rota Motos, revenda de motos novas.

## Integrantes

| Foto | Nome completo | E-mail institucional | GitHub |
|---|---|---|---|
| <img src="https://github.com/Abraaog.png" width="60"> | Abraão Gomes da Silva Araújo | abraao.silva@dcx.ufpb.br | [@Abraaog](https://github.com/Abraaog) |
| <img src="https://github.com/guigacod55.png" width="60"> | Ednaldo Guilherme Lima Cordeiro | ednaldo.lima@dcx.ufpb.br | [@guigacod55](https://github.com/guigacod55) |
| <img src="https://github.com/kaykaraujo-sys.png" width="60"> | Kayk Thierry Araujo Silva | kayk.araujo@dcx.ufpb.br | [@kaykaraujo-sys](https://github.com/kaykaraujo-sys) |

## Como executar

**Requisito:** JDK 17 ou superior (testado com OpenJDK 17.0.21). Não precisa instalar Maven: o `mvnw` baixa o Maven 3.9.9 na primeira vez.

| Windows (dois cliques) | Terminal | O que faz |
|---|---|---|
| `rodar.bat` | `javac -encoding UTF-8 -d out -sourcepath src src/emiteja/app/Main.java` e `java -cp out emiteja.app.Main` | abre o sistema em janelas (JOptionPane); os dados ficam em `dados/emiteja.json` |
| `demonstracao.bat` | `java -cp out emiteja.app.Demonstracao` | roteiro completo no console: sucesso, violações, repetição, tudo ou nada e reinício |
| `testar.bat` | `./mvnw test` (Linux/macOS) ou `mvnw.cmd test` (Windows) | roda os 65 testes JUnit 5 |
| `resetar.bat` | apagar a pasta `dados/` | volta ao estado inicial; na próxima execução os dados fictícios são recriados |

**No IntelliJ:** abra o `pom.xml` com File > Open e escolha "Open as Project". O projeto é Maven: o IntelliJ lê do `pom.xml` as pastas `src` e `teste` e baixa o JUnit. Se aparecer `ClassNotFoundException`, feche o projeto, apague a pasta `.idea` e abra o `pom.xml` de novo.

**Usuários de demonstração:** `sandra` (Gerente: faz tudo), `marcos` (Vendedor: clientes, vendas e reenvio) e `fabio` (Contador: só consulta). Não há senha; o perfil é escolhido ao entrar.

**Dados fictícios iniciais:** 5 motos (CG 160, Fazer 250, CB 500F, Biz 125 e XRE 300) e 3 clientes (Maria Souza com CPF, Auto Peças Rio Tinto com CNPJ e João Pereira sem e-mail).

## Escopo implementado

**Relação entre venda e nota:** a venda é a origem do documento. Toda venda confirmada gera exatamente um documento, e o resultado da emissão volta para a venda e o estoque (autorizado: moto Vendida; cancelado: venda cancelada e moto Disponível).

| Caso de uso | Descrição |
|---|---|
| UC01 Registrar e confirmar venda | reserva a moto e inicia a emissão, tudo na mesma transação |
| UC02 Emitir documento fiscal simulado | estados Rascunho, Processando, Autorizado, Rejeitado, Pendente e Cancelado; contrato `Autorizador` com respostas simuladas de sucesso, rejeição e indisponibilidade |
| UC03 Cancelar documento | só a gerente, em até 24 horas, com justificativa; devolve a moto ao estoque |
| UC04 Configurar política e cenário | escolhe a política de imposto (A, B ou C) e a resposta do autorizador simulado |

| Regra | Descrição |
|---|---|
| RN01 | Cada venda gera no máximo um documento; a chave de idempotência é o código da venda |
| RN02 | Pedir de novo a emissão devolve o documento existente, sem novo envio |
| RN03 | Só moto Disponível entra em venda; confirmada fica Reservada; autorizada fica Vendida |
| RN04 | Chassi com 17 caracteres, sem I, O e Q, e único |
| RN05 | CPF e CNPJ com dígitos verificadores conferidos |
| RN06 | Imposto pela política ativa na emissão (A: 10%; B: por cilindrada; C: por faixa de preço); o documento grava a política e não é recalculado |
| RN07 | Sem resposta, o documento fica Pendente e pode ser reenviado; na 3ª tentativa sem resposta, Rejeitado |
| RN08 | Só a Gerente cancela, em até 24 horas e com justificativa de 15 caracteres ou mais |
| RN09 | Cancelar o documento cancela a venda e devolve a moto a Disponível |
| RN10 | O Contador só consulta |

**Limitações conhecidas:** sem senha (RNF05 fora desta entrega); a política ativa e o cenário do simulador voltam ao padrão ao reiniciar (os documentos guardam a política usada); o reenvio de pendentes é feito por comando, sem agendador; interface em janelas JOptionPane. Detalhes em [docs/arquitetura.md](docs/arquitetura.md#8-limitações-conhecidas).

## Arquitetura

MVC com camadas. A tela só conversa com a `Loja` (Facade), que recebe repositórios, transação, autorizador e relógio pelo construtor.

```
src/emiteja/
├── modelo/        domínio: Moto, Cliente, Usuario, Venda, DocumentoFiscal, Dinheiro, enums de estado e perfil, políticas
├── servico/       casos de uso e autorização: Loja, ConfiguracaoSimulador, ControleDeAcesso
├── repositorio/   contratos: RepositorioMotos, RepositorioClientes, RepositorioDocumentos, Transacao
├── persistencia/  JSON: Banco (tudo ou nada), BancoArquivo, BancoMemoria, Json, ConversorJson
├── integracao/    contrato Autorizador e AutorizadorSimulado
├── observer/ notificacao/ singleton/ factory/   padrões de projeto
├── util/          RelogioAjustavel
└── app/           Main (monta os objetos), TelaVenda (JOptionPane), Demonstracao (console), DadosDemonstracao

teste/emiteja/     JUnit 5: modelo/, servico/, persistencia/, padroes/ e apoio/Ambiente
```

**Persistência:** um único arquivo `dados/emiteja.json`. Cada operação grava o estado inteiro em um arquivo temporário e troca o oficial com um move atômico. Se algo falha, a memória volta ao último estado gravado, então não há atualização pela metade.

## Padrões de projeto

| Padrão | Categoria | Onde | Para quê |
|---|---|---|---|
| Strategy | comportamental | `PoliticaImposto` com `AliquotaUnica` (A), `PorCilindrada` (B) e `PorFaixaDePreco` (C) | trocar o cálculo do imposto sem mexer na emissão |
| Observer | comportamental | `ObservadorDocumento`; a `Loja` avisa `NotificadorCliente` e `PainelDocumentos` depois de gravar | avisar o cliente e o painel a cada mudança de estado |
| Factory Method | criação | `CriadorObservador.criarObservador()`, sobrescrito por `CriadorNotificadorCliente` e `CriadorPainel` | o `Main` cadastra observadores sem conhecer as classes concretas |
| Singleton | criação | `PainelDocumentos.getInstancia()` | uma visão única do estado dos documentos |
| Facade | estrutural | `Loja` | a tela não enxerga repositórios, autorizador nem observadores |
| Template Method | comportamental | `PoliticaImposto.calcular()`; `Banco.executar()` com `ler()` e `gravar()` | passo fixo na classe base, detalhe na subclasse |
| Null Object | (não GoF) | `NotificadorNulo` | cliente sem e-mail, sem `if (email == null)` |

**Extensão com Strategy:** a Variante C (imposto por faixa de preço) entrou com uma classe nova e uma linha em `CatalogoPoliticas`, sem mudar `Loja`, `DocumentoFiscal` nem a persistência. Ver o commit `feat: extensão com Strategy...` e a [seção 6 da arquitetura](docs/arquitetura.md#6-extensão-demonstrável-strategy).

## Documentação

**Entrega final (Unidade III)**

- [Documento de arquitetura e diagrama de classes](docs/arquitetura.md)
- [Registros de decisão arquitetural (4 ADRs)](docs/registros-de-decisao.md)
- [Matriz de rastreabilidade](docs/matriz-de-rastreabilidade.md)
- [Relatório de validação: testes, defeitos intencionais e melhoria](docs/relatorio-de-validacao.md)
- [Declaração e registro de uso de IA](docs/uso-de-ia.md)
- [Roteiro da apresentação final](docs/roteiro-da-apresentacao.md)
- [Slides da apresentação final](docs/apresentacao-final.html) (abrir no navegador; setas ou rolagem para navegar)

**Documentação anterior (origem dos requisitos)**

- [Roteiro de Entrevista (Etapa 01)](docs/roteiro-de-entrevista.md)
- [Backlog do Produto (Etapa 02)](docs/backlog-do-produto.md)
- [Projeto Preliminar (apresentação parcial 1)](docs/projeto-preliminar.md)
- [Slides da Apresentação Parcial 2](docs/apresentacao-parcial-2.html)
- [Documento de Requisitos](docs/documento-de-requisitos.md) ([.docx](docs/DocumentoDeRequisitosEmiteJa.docx))

**O que foi revisto em relação aos requisitos:** o protótipo citado na revisão 2.1 (Node.js) foi substituído pela implementação em Java exigida na Unidade III; a regra de perfil saiu do domínio para a camada de serviço; foram acrescentados o prazo de 24 horas no cancelamento (RN08), a persistência em JSON com tudo ou nada e a Variante C da política de imposto.

## Repositório

- **Repositório:** https://github.com/Abraaog/AutomacaoNotaFiscal
- **Branch principal:** `main`
