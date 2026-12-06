# Android com o visual do iPhone — design curto

**Intenção:** o dono achou o layout do app Android péssimo (visual padrão do Material: fundo lilás, cartões cinza, sem hierarquia). O Android passa a seguir o visual do app iOS, para quem usa os dois reconhecer o app e a loja/site mostrarem a mesma coisa.

**Objetivos:** tema e as quatro telas (Biblioteca, Estatísticas, Ajustes, Leitor) com a cara do iOS, em claro e escuro, nos três idiomas.
**Fora do escopo:** mudar leitura, importação, anúncios, compra, dados ou textos existentes; recursos que o Android ainda não tem (flashcards, livros, conquistas, aferição de velocidade).
**Anti-objetivo:** imitar o iOS de forma quebrada no Android (gestos e navegação continuam os do Android: voltar do sistema, seletor de arquivos).

**Abordagens consideradas:**
1. Trocar o tema e redesenhar as telas no Compose atual, sem biblioteca nova (gráfico desenhado com Canvas). **Escolhida** — é a única que reaproveita tudo o que já funciona.
2. Visual próprio Material 3 com a marca — descartada pelo dono (prefere igual ao iPhone).
3. Código compartilhado com o iOS — não se aplica: os dois apps são nativos e separados.

**Decidido com o dono:**
- Tema: azul do iOS como destaque (#007AFF / #0A84FF no escuro), fundo #F2F2F7 com cartões brancos; escuro: fundo preto, cartões #1C1C1E. Vermelho só na letra de foco. Títulos grandes em negrito. Barra de abas branca, item ativo azul, sem pílula.
- Biblioteca: linha com título, trecho do texto, selo de % (azul; verde quando terminado), barra fina, "N palavras" e tempo restante. Estado vazio com ícone grande e botão "Importar".
- Estatísticas: cartão de sequência de dias (chama), cartão em degradê azul→roxo com tempo economizado em número grande, gráfico de barras dos últimos 7 dias, grade de métricas, últimas leituras.
- Ajustes: lista agrupada estilo iOS (título da seção pequeno acima do cartão, linhas com ícone); quando a compra não está disponível, texto explicando em vez de botão cinza.
- Leitor: palavra domina a tela, barras finas, play redondo grande, velocidade num chip com − e +.

**Deixado ao construtor:** espaçamentos, tamanhos exatos, ícones Material equivalentes aos SF Symbols, textos novos necessários (em pt/en/es).
