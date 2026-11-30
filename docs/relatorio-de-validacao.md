# Relatório de Validação: EmiteJá

## 1. Como executar

```bash
./mvnw test          # Linux/macOS
mvnw.cmd test        # Windows (ou dois cliques em testar.bat)
```

Ambiente usado: Windows 10, OpenJDK 17.0.21 (Microsoft), Maven 3.9.9 (baixado pelo Maven Wrapper), JUnit 5.11.3.

## 2. Resultado

```
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0 -- in emiteja.modelo.DocumentoFiscalTest
[INFO] Tests run: 32, Failures: 0, Errors: 0, Skipped: 0 -- in emiteja.modelo.RegrasDoModeloTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in emiteja.padroes.PadroesTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in emiteja.persistencia.PersistenciaTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0 -- in emiteja.servico.LojaTest
[INFO] Tests run: 65, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

São 65 execuções (os testes parametrizados contam cada partição). Entre elas, há 38 métodos de teste distintos. Cada um confere resultado ou invariante do domínio, e não getters ou mensagens impressas.

| Exigência das orientações | Onde está |
|---|---|
| 12 ou mais cenários distintos | 38 métodos em 5 classes |
| As regras cobertas com caminho válido e violação | RN01 a RN10, ver `docs/matriz-de-rastreabilidade.md` |
| Fronteira de pelo menos duas regras | cilindrada 160/161 e 500/501 (RN06), preço 20.000,00/20.000,01 e 40.000,00/40.000,01 (extensão), justificativa 14/15 e prazo 24h/24h+1min (RN08), chassi 16/17/18 (RN04), 2ª/3ª tentativa (RN07) |
| Autorização negada | `LojaTest.autorizacaoNegadaNaCamadaDeServico` (contador vende, vendedor cancela, cadastra moto e configura) |
| Transição de estado proibida | `DocumentoFiscalTest.transicoesProibidasSaoRecusadas`, `canceladoNaoVaiParaNenhumEstado` |
| Repetição sem efeito duplicado | `LojaTest.repeticaoNaoDuplicaEfeito`, `cancelamentoEhFeitoUmaVezSo`, `reenvioDePendente` |
| Tudo ou nada | `PersistenciaTest.falhaNaGravacaoDesfazTudo`, `regraVioladaNaoAlteraArquivo` |
| Reinício | `PersistenciaTest.dadosSobrevivemAoReinicio` |
| Um teste por padrão | `PadroesTest` e `RegrasDoModeloTest.politica*` |

## 3. Falhas tratadas durante o desenvolvimento

- **Histórico conferido do jeito errado.** Um teste de reinício esperava "histórico + 1" depois do cancelamento, mas o objeto vendido já era o mesmo que foi cancelado. O teste foi corrigido para comparar os dois históricos inteiros, o que é mais forte.
- **Teste fraco removido.** Um teste do `NotificadorCliente` só conferia um getter; foi removido, porque o comportamento já é verificado em `nullObjectEvitaTesteDeNulo`.

## 4. Capacidade de detectar defeitos (dois defeitos intencionais)

Os dois defeitos foram introduzidos numa **cópia temporária** do projeto (fora do repositório), um de cada vez. Em cada caso o teste falhou e, depois de restaurar o arquivo, voltou a passar. A versão entregue tem as regras corretas e os 65 testes passando.

### Defeito 1: fronteira da justificativa (RN08)

Arquivo `src/emiteja/modelo/DocumentoFiscal.java`, método `validarCancelamento()`:

```java
// correto
if (justificativa == null || justificativa.trim().length() < TAMANHO_MINIMO_JUSTIFICATIVA) {
// defeito: comparação invertida na fronteira
if (justificativa == null || justificativa.trim().length() <= TAMANHO_MINIMO_JUSTIFICATIVA) {
```

Comando: `./mvnw test -Dtest=DocumentoFiscalTest`

```
[ERROR] Tests run: 13, Failures: 1, Errors: 0, Skipped: 0 <<< FAILURE! -- in emiteja.modelo.DocumentoFiscalTest
[ERROR] emiteja.modelo.DocumentoFiscalTest.rn08FronteiraDaJustificativa <<< FAILURE!
org.opentest4j.AssertionFailedError: Unexpected exception thrown:
    java.lang.IllegalArgumentException: A justificativa precisa ter ao menos 15 caracteres
```

Depois de restaurar: `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`.

**Leitura:** com o defeito, uma justificativa de exatamente 15 caracteres passou a ser recusada. Só um teste de fronteira (14 e 15) pega esse tipo de erro.

### Defeito 2: retirar o desfazer da transação (tudo ou nada)

Arquivo `src/emiteja/persistencia/Banco.java`, método `executar()`:

```java
} catch (RuntimeException erro) {
    carregar();      // correto: descarta a memória e volta ao último estado gravado
    throw erro;
}
// defeito: a linha carregar(); foi comentada
```

Comando: `./mvnw test -Dtest=PersistenciaTest`

```
[ERROR] Tests run: 5, Failures: 1, Errors: 0, Skipped: 0 <<< FAILURE! -- in emiteja.persistencia.PersistenciaTest
[ERROR] emiteja.persistencia.PersistenciaTest.falhaNaGravacaoDesfazTudo <<< FAILURE!
[ERROR]   PersistenciaTest.falhaNaGravacaoDesfazTudo:76 expected: <true> but was: <false>
```

Depois de restaurar: `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`.

**Leitura:** sem o `carregar()`, a falha de gravação deixava na memória uma venda e um documento que nunca foram gravados: uma atualização parcial. O teste percebe isso porque a lista de documentos não fica vazia.

## 5. Melhoria concreta: numeração e contagem derivadas dos dados gravados

**Antes (até a parcial 2):**

```java
// DocumentoFiscal
private static int proximoNumero = 1;
...
this.numero = proximoNumero++;

// Loja
private int motosDisponiveis;
private int totalVendas;
...
totalVendas++;
motosDisponiveis--;
private String gerarCodigoVenda() { return String.format("V-%04d", totalVendas + 1); }
```

**Problema.** O número do documento vinha de um contador `static` e a quantidade de motos disponíveis era um contador mantido à mão. Com persistência, o sistema reinicia, o contador volta a 1 e o próximo documento repetiria o número 1. O contador estático também passava de um teste para outro (os números dependiam da ordem dos testes). E `motosDisponiveis` era uma segunda cópia de uma informação que já está nas motos: se uma operação falhasse no meio, as duas poderiam divergir.

**Depois:**

```java
// Loja
private int proximoNumero() {
    return documentos.listarDocumentos().stream().mapToInt(DocumentoFiscal::getNumero).max().orElse(0) + 1;
}
public int contarMotosDisponiveis() {
    return listarMotosDisponiveis().size();
}
```

**Por que ficou melhor.** Há uma única fonte de verdade, os dados gravados. O número continua certo depois de reiniciar, nenhum estado escondido passa entre testes e a contagem nunca diverge do estoque.

**Evidência.** `PersistenciaTest.dadosSobrevivemAoReinicio` reabre o arquivo e confere que a próxima venda é `V-0003` / documento nº 3. O cenário 12 da demonstração mostra a mesma coisa.

**Outras melhorias da mesma revisão:** a permissão saiu de `Venda.cancelar()` (texto `"Gerente"` no domínio) para `ControleDeAcesso` no serviço, com `Perfil` e `Permissao` como enums; `Notificador` passou de classe abstrata para interface; estados em `String` viraram enums com máquina de estados explícita; `double` virou `Dinheiro` (BigDecimal).
