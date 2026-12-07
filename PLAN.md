# OneWord — plano vivo

Leitor de leitura dinâmica (uma palavra por vez) para iPhone/iPad/Mac, Android, Chrome e navegador.

## Ler no iPhone, iPad e Mac {#ios}
tech: app SwiftUI + SwiftData, AdMob/UMP, StoreKit
files: [OneWord/**, OneWord.xcodeproj/**, Package.swift, Products.storekit]
links: [chrome, site]

- [x] Publicar na App Store em 174 países (sem a China continental) {#ios-worldwide}
  by: claude
- [x] Enviar a versão 1.0.3 com a nova classificação etária respondida {#ios-103}
  by: claude
- [x] Cobrir o app iOS com a mensagem de consentimento europeia do AdMob e corrigir a política de privacidade dele no AdMob {#ios-admob-consent}
  by: claude
  tech: mensagem "OneWord - GDPR" agora cobre Android e iOS; URL do iOS no AdMob trocada de uaifi-site para oneword/privacy.html

## Ler no Android {#android}
tech: app nativo Kotlin + Jetpack Compose (AGP 9, Kotlin embutido), Room, AdMob + UMP, Play Billing
files: [android/**]
links: [chrome, site]

- [x] Montar o projeto Android que compila e roda os testes {#android-scaffold}
  by: claude
- [x] Ler um texto palavra por palavra com o ponto de foco, a velocidade e as pausas iguais às do iPhone {#android-reader}
  by: claude
  tech: port de ORPHelper, RSVPConfiguration.duration e TextParser, com testes espelhando o iOS
- [x] Guardar a biblioteca e continuar de onde parou {#android-library}
  by: claude
- [x] Importar TXT, EPUB, PDF e artigos da web {#android-import}
  by: claude
  tech: jsoup (EPUB/HTML), pdfbox-android (PDF), só HTTPS; PDF, EPUB, TXT e web testados no emulador
- [x] Receber textos e links de outros apps e da extensão do Chrome (`oneword://`), pedindo confirmação antes de baixar um link {#android-intake}
  by: claude
- [x] Mostrar estatísticas de leitura (palavras, sessões, velocidade média, sequência de dias) {#android-stats}
  by: claude
- [ ] Mostrar anúncios só depois do consentimento e vender a remoção dos anúncios com o preço da Play Store {#android-monetize}
  from: agent
  tech: UMP antes de inicializar o AdMob; banner rotulado "Anúncio"; produto com.oneword.removeads; IDs reais do AdMob no build de release; produto ativo na Play (opção "buy", compatível com versões anteriores). Falta testar a compra com um testador de licença e publicar a mensagem UMP cobrindo o Android
- [x] Traduzir o app para português, inglês e espanhol {#android-i18n}
  by: claude
- [~] Deixar o app pronto para a conformidade antes de publicar {#android-compliance}
  by: claude
  tech: itens 4, 7, 10–12, 15, 17, 22, 25–27, 29, 32, 36–38, 40 do checklist — sem tráfego HTTP aberto, deep link validado, política de privacidade cobrindo o Android, formulário "Segurança dos dados" da Play, licenças das bibliotecas na tela, chave de assinatura fora do repositório, rodada Android no docs/CONFORMIDADE.md
  - [x] Rodar a conformidade completa do Android {#android-compliance-round}
    by: claude
    tech: docs/CONFORMIDADE.md 2026-12-06: ✅20 ⚠️5 ❌0 (após o BouncyCastle); falta só o merge do PR #21 (#11, #25)
  - [x] Trocar a biblioteca de criptografia do leitor de PDF por uma versão sem falhas conhecidas {#android-bouncycastle}
    by: claude
    tech: restrição no Gradle força BouncyCastle 1.87 (pdfbox-android trazia 1.72 com CVEs); PDF cifrado testado no build de release com R8 (9cb171a)
- [x] Deixar o app Android com a mesma cara do iPhone {#android-look}
  by: claude
  tech: tema (cores iOS, títulos grandes, barra de abas) + Biblioteca, Estatísticas, Ajustes e Leitor redesenhados no Compose
- [x] Publicar na Google Play {#android-publish}
  by: claude
  tech: conta Novo Consultoria (organização, sem teste fechado obrigatório); app criado no Play Console e no AdMob; chave de upload em ~/.oneword-keys; 1.0.0 (1) no teste interno desde 2026-12-06. Produto com.oneword.removeads ativo desde 2026-12-06 (R$ 9,90 / US$ 1,99, demais países convertidos pela Play). PRs #21 e #23 no master desde 2026-12-06. 1.0.1 (2) enviado para revisão de produção em 2026-12-06 (lançamento completo, 176 países + resto do mundo, sem a China) e aprovado: no ar na Play desde 2026-12-06 (play.google.com/store/apps/details?id=com.oneword.rsvp)
  - [~] Vincular a loja da Play ao app no AdMob {#android-admob-store}
    by: claude
    tech: loja vinculada em 2026-12-07 (Google Play, com.oneword.rsvp); verificação do app-ads.txt ainda falha com "site do desenvolvedor não encontrado na ficha", embora a ficha mostre rogerinhoduraes.github.io/oneword/ e rogerinhoduraes.github.io/app-ads.txt esteja correto (pub-4791753177590529). Provável atraso do rastreador com a ficha recém-publicada: repetir "Verificar se há atualizações" no AdMob. Até lá a veiculação fica limitada
  - [ ] Testar a compra "Remover anúncios" de ponta a ponta no app publicado {#android-purchase-e2e}
    from: agent
  - [ ] Atualizar androidx.fragment e a exibição de ponta a ponta apontadas pela Play {#android-play-recs}
    from: agent
    tech: 3 ações recomendadas no painel da versão 2 (1.0.1): androidx.fragment desatualizado, edge-to-edge indisponível para alguns usuários, APIs de edge-to-edge descontinuadas
  - [x] Preparar ícone, imagem de destaque, capturas e textos da ficha (en/pt/es) {#android-store-assets}
    by: claude
    tech: android/store/ (listing.md, icon-512.png, feature-1024x500-{pt,en,es}.png, screenshots/phone-{pt,en,es}/)
  - [x] Rascunhar as respostas das declarações da Play para o dono aprovar {#android-declarations-draft}
    by: claude
    tech: android/store/declaracoes.md
  - [x] Configurar a mensagem de consentimento europeia do AdMob para o app Android {#android-ump-message}
    by: claude
  - [x] Preencher a ficha da loja em pt-BR, en-US e es-419 no Play Console {#android-listing-console}
    by: claude
  - [x] Preencher categoria e declarações do conteúdo do app (privacidade, anúncios, login, público-alvo, ID de publicidade, segurança dos dados, governo/finanças/saúde) {#android-app-content}
    by: claude
    tech: segurança dos dados marca os dados do AdMob como coletados e compartilhados, como diz a página do Google para o SDK
  - [x] Informar o e-mail de contato e responder a classificação etária (IARC) {#android-contact-iarc}
    by: claude
    tech: contato rogerinho.duraes@gmail.com + site; IARC: Livre (ClassInd/ESRB), PEGI 3, 3+ no resto do mundo
  - [x] Acrescentar o Android à política de privacidade e publicar {#android-privacy-policy}
    by: claude
    tech: commits 64d5703, c4fcef5 e 8e9e809 (backup do sistema, arrependimento de 7 dias) no PR #21 (fix/conformidade-20261206), no ar desde o merge do PR #21 (6737f8d, 2026-12-06)

## Enviar artigos pelo Chrome {#chrome}
tech: extensão Manifest V3
files: [chrome-extension/**]
links: [ios, android]

## Ler no navegador {#cloud}
tech: servidor Node.js + leitor web
files: [oneword-cloud/**]

## Mostrar o site e as páginas legais {#site}
tech: GitHub Pages
files: [docs/**]
links: [ios, android]

## decisions
- 2026-12-06 — Política de privacidade: Novo Consultoria & Software Ltda é a controladora dos apps iOS e Android (o app iOS também está em nome da empresa); sem CNPJ por enquanto; mensagens de contato guardadas até 12 meses após a resposta; a página vai ao ar sem a faixa de rascunho, com a marca [REVISAR COM JURÍDICO] só em comentário, até a revisão jurídica.
- 2026-12-06 — Primeira publicação do Android vai direto para produção, nos mesmos países do iPhone (sem China), versão 1.0.1 (2) com o visual novo. O PR #23 entra no master antes do envio, junto com a política de privacidade atualizada para o Android; mensagem de consentimento (UMP/GDPR) do AdMob configurada para o app Android. Respostas das declarações da Play passam pelo dono antes de enviar.
- 2026-12-06 — Visual do Android passa a seguir o do app iOS (azul do sistema, fundo cinza-claro com cartões brancos, lista agrupada, títulos grandes), a pedido do dono que achou o padrão Material ruim. Só tema e telas mudam; spec em `docs/superpowers/specs/2026-12-06-android-visual-ios-design.md`.
- 2026-12-06 — Android como app nativo em Kotlin + Jetpack Compose, numa pasta `android/` no mesmo repositório. Alternativa descartada: empacotar o leitor web do `oneword-cloud` (TWA), porque AdMob e Play Billing não funcionam num app web empacotado. Escopo da primeira versão: leitor, biblioteca, importação (TXT/EPUB/PDF/web), compartilhamento e `oneword://`, estatísticas, anúncios com consentimento, compra para remover anúncios, 3 idiomas. Fica para depois: OCR por câmera (ML Kit), narração, tradução, flashcards e resumos.
- 2026-12-06 — Componente novo "Ler no Android": já tem tarefas próprias, arquivos que nenhum outro componente cobre (`android/**`) e remover mudaria o produto.
- 2026-12-06 — Publicação na Google Play pela conta de desenvolvedor da Novo Consultoria, pacote permanente `com.oneword.rsvp`. A Novo Consultoria passa a ser controladora dos dados e vendedora identificada (política de privacidade e ficha da loja). Primeiro envio vai para teste interno; a chave de upload fica fora do repositório.
