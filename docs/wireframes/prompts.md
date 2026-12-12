# Especificação dos wireframes — Mind Check

Atualizado em 08/10/2026. Este arquivo substitui as instruções antigas de geração de imagens. A versão anterior está preservada em `arquivo/versao-anterior-2026-10-08.zip`.

## Método e apresentação

Os 13 desenhos são wireframes de baixa fidelidade, produzidos pelo gerador local `gerar_wireframes.py`. As mesmas formas e textos geram PNG e SVG. Os textos de interface vêm dos recursos XML do aplicativo; valores de conta, datas e registros são fictícios. Nenhum dado salvo no aparelho é lido ou alterado.

Caixas, linhas e rostos esquemáticos representam a estrutura atual. Os formulários mostram todo o conteúdo rolável; a altura da imagem não equivale à altura de uma tela de aparelho. O fundo real (#EAF4FB), o gradiente verde do card motivacional e os emojis coloridos são simplificados em cinza. O botão de PDF mantém vermelho para registrar o destaque solicitado.

## Telas e fluxos

| Arquivo | Conteúdo representado | Fonte principal |
| --- | --- | --- |
| 01-login | Entrar/Criar conta, e-mail, senha e entrada | fragment_auth.xml, AuthFragment.kt |
| 02-cadastro | Nome, e-mail, senha e confirmação | fragment_auth.xml, AuthFragment.kt |
| 03-diario | Mensagem com símbolo de IA, indicadores iguais, busca, emoção, cinco cards e Mostrar mais | fragment_thought_list.xml, ThoughtListFragment.kt |
| 04-novo-registro | Data/hora, situação, pensamento, crença, emojis, intensidade e salvar | fragment_thought_editor.xml, ThoughtEditorFragment.kt |
| 05-editar-registro | Formulário preenchido, salvar e excluir | fragment_thought_editor.xml, ThoughtEditorFragment.kt |
| 06-detalhes | Consulta em diálogo, editar/excluir/fechar | ThoughtListFragment.kt |
| 07-resumo | Período, PDF destacado, total, emoção frequente e semanas | fragment_thought_summary.xml, ThoughtSummaryFragment.kt |
| 08-perfil | Dados locais e ações rápidas, incluindo notificações | fragment_profile.xml, ProfileFragment.kt |
| 09-exclusao | Confirmação de exclusão em diálogo | ThoughtListFragment.kt, ThoughtEditorFragment.kt |
| 10-pdf-pronto | Compartilhar, fechar e salvar PDF | ThoughtSummaryFragment.kt, pdf_strings.xml |
| 11-compartilhar-pdf | Seletor de aplicativos do Android | ThoughtPdfExporter.kt, fluxo ACTION_SEND |
| 12-salvar-pdf | Seletor de arquivos do Android | ThoughtSummaryFragment.kt, contrato CreateDocument |
| 13-notificacoes | Mensagem às 9h e felicitação após registrar | AppNotifications.kt, notifications.xml |

Os layouts ficam em `app/src/main/res/layout`, os textos em `app/src/main/res/values` e as classes em `app/src/main/java/br/com/mcoder/primeiroprojeto` e suas subpastas.

## Regras representadas

- A barra inferior tem Diário, Registrar, Resumo e Perfil. Aparece no diário, resumo e perfil; novo registro e edição usam o botão de voltar.
- O diário inicia com até cinco registros; Mostrar mais libera outros cinco. Busca e filtro por emoção consideram todos os registros antes desse limite.
- Cada card de registro exibe o emoji à esquerda, com a legenda incorporada à representação da imagem. Não há a antiga legenda azul separada.
- O card motivacional usa um símbolo de IA, sem legenda abaixo da frase.
- A seleção oferece nove emojis uniformes com suas legendas: Alegria, Ansiedade, Tristeza, Desânimo, Raiva, Medo, Surpresa, Vergonha e Sono. Os desenhos representam rostos em tamanho equivalente a 64 dp do seletor atual.
- Crença e intensidade oferecem todos os números de 0 a 10. A intensidade fica abaixo dos emojis. As opções estão em três linhas, acompanhando a largura disponível no formulário.
- O resumo filtra as estatísticas por período. O botão vermelho abaixo de Período exporta todos os registros da conta, de todas as datas, agrupados por data no PDF.
- O resumo não contém o botão Ver registros do período.
- Configurar notificações abre as configurações do sistema; não existe uma tela própria do aplicativo para esse ajuste.
- Compartilhar, salvar e notificações são interfaces do Android. Disposição e aplicativos disponíveis variam conforme o aparelho.
- A mensagem diária ocorre às 9h no horário local. A felicitação corresponde à criação de um registro. As notificações dependem da autorização do sistema e usam mensagens locais.

## Arquivos e reprodução

Abra `index.html` para consultar a galeria. Os PNG têm 960 px de largura; os SVG podem ser ampliados. `visao-geral.png` reúne os desenhos e `manifesto.json` lista títulos e dimensões. O pacote completo fica em `../wireframes-mind-check.zip`.

Execute na raiz do projeto, com Python e Pillow disponíveis:

```powershell
python docs/wireframes/gerar_wireframes.py
```

O gerador atualiza imagens, SVG, visão geral, manifesto e ZIP. Valida limites e sobreposições de texto. A galeria e esta especificação são mantidas manualmente. Ao alterar o aplicativo, revise também a estrutura desenhada: ler textos XML não sincroniza automaticamente posições ou novas funcionalidades. A data da versão e os exemplos ficam no gerador.

