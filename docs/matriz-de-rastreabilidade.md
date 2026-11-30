# Matriz de Rastreabilidade: EmiteJá

Caminhos relativos à raiz do repositório. Testes em `teste/emiteja/...`; a coluna "Demonstração" aponta para o cenário do roteiro de console (`demonstracao.bat`, classe `emiteja.app.Demonstracao`) e para o menu da tela (`rodar.bat`).

## Casos de uso

| Caso de uso | Implementação | Testes | Demonstração |
|---|---|---|---|
| UC01 Registrar e confirmar venda | `servico/Loja.vender()`; `modelo/Venda` (construtor reserva a moto) | `LojaTest.vendaAutorizada`, `rn03NaoVendeMotoIndisponivel`, `referenciasInexistentesEDuplicidades` | Cenários 2 e 4; menu 7 |
| UC02 Emitir documento fiscal simulado | `Loja.vender()` e `Loja.enviar()`; `modelo/DocumentoFiscal`; `integracao/Autorizador`, `AutorizadorSimulado` | `DocumentoFiscalTest.*`, `LojaTest.repeticaoNaoDuplicaEfeito`, `reenvioDePendente`, `autorizadorEhIdempotente` | Cenários 2, 3, 6 e 7; menus 8 e 9 |
| UC03 Cancelar documento | `Loja.cancelar()`; `DocumentoFiscal.validarCancelamento()` e `cancelar()`; `Venda.cancelar()`; `Moto.liberar()` | `LojaTest.cancelamentoEhFeitoUmaVezSo`, `cancelamentoSemRespostaNaoAlteraNada`, `prazoDeCancelamentoPelaLoja`; `DocumentoFiscalTest.rn08*`, `rn09*` | Cenários 8 e 9; menu 10 |
| UC04 Configurar política e cenário | `Loja.trocarPolitica()`; `servico/ConfiguracaoSimulador.trocarCenario()`; `modelo/CatalogoPoliticas` | `LojaTest.rn06PoliticaGravadaNoDocumento`, `autorizacaoNegadaNaCamadaDeServico`; `RegrasDoModeloTest.politicaCEntraPeloCatalogoEFuncionaNaVenda` | Cenário 10; menu 11 |
| Manter estoque e clientes (apoio) | `Loja.cadastrarMoto()`, `cadastrarCliente()` | `LojaTest.referenciasInexistentesEDuplicidades` | Menus 5 e 6 |

## Regras de negócio

| Caso e regra | Regra | Implementação | Testes | Demonstração |
|---|---|---|---|---|
| UC02 / RN01 | Cada venda gera no máximo um documento; a chave de idempotência é o código da venda | `Loja.solicitarEmissao()`; `RepositorioDocumentos.buscarPorVenda()`; `RequisicaoAutorizacao.de()` (chave `VENDA-<código>`); `AutorizadorSimulado.autorizar()` | `LojaTest.repeticaoNaoDuplicaEfeito`, `autorizadorEhIdempotente` | Cenário 3; menu 8 |
| UC02 / RN02 | Pedir de novo a emissão devolve o documento existente, sem novo envio | `Loja.solicitarEmissao()` (não abre transação nem chama o autorizador) | `LojaTest.repeticaoNaoDuplicaEfeito` (chamadas e gravações não mudam) | Cenário 3; menu 8 mostra as chamadas antes e depois |
| UC01 / RN03 (mudança de estado) | Só moto Disponível entra em venda; confirma vai para Reservada; autorizado vai para Vendida | `Moto.reservar()`, `marcarVendida()`; `Venda` (construtor); `DocumentoFiscal.autorizar()` | `RegrasDoModeloTest.rn03MotoSoEntraEmVendaQuandoDisponivel`; `LojaTest.rn03NaoVendeMotoIndisponivel`; `DocumentoFiscalTest.autorizarMudaEstadoEMoto` | Cenário 4 |
| Estoque / RN04 (consistência) | Chassi com 17 caracteres, sem I, O e Q, e único | `Moto.chassiValido()`; `Loja.cadastrarMoto()` | `RegrasDoModeloTest.rn04AceitaChassi...`, `rn04RecusaChassiForaDoPadrao` (16 e 18 caracteres = fronteira); `LojaTest.referenciasInexistentesEDuplicidades` | Menu 5 com chassi inválido ou repetido |
| Clientes / RN05 (consistência) | CPF e CNPJ com dígitos verificadores conferidos e sem repetição | `Cliente` (construtor, `cpfValido`, `cnpjValido`); `Loja.cadastrarCliente()` | `RegrasDoModeloTest.rn05AceitaCpfECnpj...`, `rn05RecusaDigitoVerificador...`; `LojaTest.referenciasInexistentesEDuplicidades` | Menu 6 com CPF errado |
| UC02, UC04 / RN06 (política com alternativas) | Imposto pela política ativa no momento da emissão; o documento grava a política e não é recalculado | `PoliticaImposto` (Strategy), `AliquotaUnica`, `PorCilindrada`, `PorFaixaDePreco`; `DocumentoFiscal` (construtor) | `RegrasDoModeloTest.politicaA...`, `politicaBRespeitaAsFronteirasDeCilindrada` (160/161, 500/501), `politicaCRespeitaAsFronteirasDePreco`; `LojaTest.rn06PoliticaGravadaNoDocumento` | Cenário 10; menu 11 |
| UC02 / RN07 (mudança de estado) | Sem resposta fica Pendente; reenvio; na 3ª tentativa sem resposta, Rejeitado | `DocumentoFiscal.registrarIndisponibilidade()`, `iniciarEnvio()`; `EstadoDocumento.podeIrPara()`; `Loja.reenviar()`, `reenviarPendentes()` | `DocumentoFiscalTest.rn07TerceiraIndisponibilidadeRejeita` (fronteira), `transicoesProibidasSaoRecusadas`, `canceladoNaoVaiParaNenhumEstado`; `LojaTest.reenvioDePendente` | Cenário 6; menu 9 |
| UC03 / RN08 (perfil e prazo) | Só Gerente cancela, em até 24 horas e com justificativa de 15 ou mais caracteres | `Perfil`, `Permissao`, `ControleDeAcesso.exigir()`; `DocumentoFiscal.validarCancelamento()` | `DocumentoFiscalTest.rn08FronteiraDaJustificativa` (14/15), `rn08FronteiraDoPrazo` (24h/24h+1min); `LojaTest.autorizacaoNegadaNaCamadaDeServico`, `prazoDeCancelamentoPelaLoja` | Cenários 5, 8 e 9; menu 10 com `marcos` |
| UC03 / RN09 (consistência, tudo ou nada) | Cancelar cancela a venda e devolve a moto a Disponível, uma única vez | `DocumentoFiscal.cancelar()`, `Venda.cancelar()`, `Moto.liberar()`; `Loja.cancelar()` em `Transacao` | `DocumentoFiscalTest.rn09CancelarDevolveAMoto`; `LojaTest.cancelamentoEhFeitoUmaVezSo`, `cancelamentoSemRespostaNaoAlteraNada` | Cenário 8 |
| Todos / RN10 (perfil) | Contador só consulta | `Perfil.CONTADOR` sem permissões; `ControleDeAcesso.exigir()` em toda escrita da `Loja` | `LojaTest.autorizacaoNegadaNaCamadaDeServico` | Cenário 5; entrar como `fabio` |

## Requisitos de persistência e integridade

| Requisito | Implementação | Testes | Demonstração |
|---|---|---|---|
| Dados continuam depois de reiniciar | `persistencia/BancoArquivo`; `Banco.carregar()` | `PersistenciaTest.dadosSobrevivemAoReinicio` | Cenário 12; fechar e abrir `rodar.bat` |
| Tudo ou nada (venda: moto + venda + documento) | `Banco.executar()` (recarrega em caso de erro); `BancoArquivo.gravar()` (temporário + move atômico) | `PersistenciaTest.falhaNaGravacaoDesfazTudo`, `regraVioladaNaoAlteraArquivo`; `PadroesTest.observerSoRecebeOQueFoiGravado` | Cenário 11 |
| Repetição sem efeito duplicado | `Loja.solicitarEmissao()`; máquina de estados impede cancelar ou reenviar de novo | `LojaTest.repeticaoNaoDuplicaEfeito`, `cancelamentoEhFeitoUmaVezSo`, `reenvioDePendente` | Cenários 3 e 8 |
| Referência inexistente recusada | `Loja.vender()` (moto e cliente obrigatórios); `Banco.motoObrigatoria()` na leitura | `LojaTest.referenciasInexistentesEDuplicidades`; `PersistenciaTest.arquivoCorrompidoEhRecusado` | Menu 7 sem clientes |

## Padrões de projeto

| Padrão | Classes | Teste |
|---|---|---|
| Strategy | `PoliticaImposto`, `AliquotaUnica`, `PorCilindrada`, `PorFaixaDePreco` | `RegrasDoModeloTest.politica*`, `LojaTest.rn06PoliticaGravadaNoDocumento` |
| Observer | `ObservadorDocumento`, `NotificadorCliente`, `PainelDocumentos`, `Loja` | `PadroesTest.observerSoRecebeOQueFoiGravado` |
| Factory Method | `CriadorObservador`, `CriadorNotificadorCliente`, `CriadorPainel` | `PadroesTest.factoryMethodDelegaACriacao` |
| Singleton | `PainelDocumentos` | `PadroesTest.singletonMantemUmaLinhaPorDocumento` |
| Null Object | `NotificadorNulo` | `PadroesTest.nullObjectEvitaTesteDeNulo` |
| Facade | `Loja` | todos os testes de `LojaTest` |
