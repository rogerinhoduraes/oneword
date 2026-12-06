# Conformidade — OneWord

## Rodada 2026-12-06 · completa (Android, antes da primeira publicação na Play)
Perfil: app Android (leitor RSVP), sem login, sem servidor próprio; textos, progresso e estatísticas só no aparelho; anúncios AdMob com consentimento UMP (o SDK coleta e compartilha identificadores, IP, interações e diagnóstico com o Google); compra única "Remover anúncios" pela Google Play; sem IA. Controladora: Novo Consultoria & Software Ltda.

| # | Requisito | Status | Severidade | Evidência / motivo | Ação |
|---|-----------|--------|-----------|--------------------|------|
| 1 | Autenticação segura | N/A | ALTA | Não há login | — |
| 2 | Controle de acesso | N/A | ALTA | Sem contas nem dados por usuário em servidor | — |
| 3 | Criptografia de dados | ✅ | ALTA | Banco Room e DataStore no armazenamento privado do app; nada vai a servidor próprio. O backup automático do Android (`AndroidManifest.xml:9`, `allowBackup="true"`) copia esses dados para a conta Google do próprio usuário, cifrado pelo sistema | — (política cita o backup do sistema, 8e9e809 no PR #21) |
| 4 | HTTPS / TLS | ✅ | ALTA | `usesCleartextTraffic="false"` (`AndroidManifest.xml:14`); AdMob, UMP e Play por HTTPS | — |
| 5 | Hashing de senhas | N/A | ALTA | Não guarda senha | — |
| 6 | SQL Injection | ✅ | ALTA | Só DAOs anotados do Room; nenhum `rawQuery`/`execSQL` no código | — |
| 7 | XSS / CSRF | ✅ | ALTA | Sem WebView; HTML importado vira texto puro (`importer/HtmlText.kt`); URL limitada a http(s) (`DeepLink.safeWebUrl`), 15 s e 5 MB (`WebArticleExtractor.kt:13-24`); link `oneword://open` pede confirmação (`core/DeepLink.kt`) | — |
| 8 | Rate limiting | N/A | ALTA | Sem API ou formulário próprio | — |
| 9 | Proteção de APIs | N/A | ALTA | Sem API própria; o ID do app AdMob é público por desenho | — |
| 10 | Auditoria de dependências | ✅ | ALTA | OSV 2026-12-06: 0 vulnerabilidades nas 9 dependências diretas principais. O `pdfbox-android` 2.0.27.0 puxava BouncyCastle 1.72 (12 avisos, ex.: CVE-2024-29857, CVE-2023-33202, CVE-2025-8916); restrição no Gradle força 1.87 (`app/build.gradle.kts:135-142`, OSV 0). Conferido no `releaseRuntimeClasspath` (1.72 → 1.87) e no aparelho: build de release com R8 abriu um PDF cifrado (AES-128) sem erro. O lint ainda aponta `TrustAllX509TrustManager` dentro do jar do BouncyCastle (código da biblioteca, não usado nas conexões do app) | Repetir OSV a cada release (#39) |
| 11 | Política de privacidade | ✅ | MÉDIA | Seção do Android, controlador, endereço, e-mail, retenção e backup do sistema (iCloud/Google) no PR #21 (`docs/privacy.html`, c4fcef5 e 8e9e809); link nos Ajustes (`SettingsScreen.kt:144`) e na Play | — (no ar desde o merge do PR #21, 2026-12-06) |
| 12 | Bases legais | ✅ | MÉDIA | Tabela de finalidades e bases do art. 7º na política (marcada [REVISAR COM JURÍDICO]) | Revisão jurídica |
| 13 | Minimização de dados | N/A | MÉDIA | Sem formulário ou cadastro | — |
| 14 | Finalidades documentadas | ✅ | MÉDIA | `android/store/declaracoes.md` + formulário de segurança dos dados da Play + tabela da política | — |
| 15 | Gestão de consentimento | ✅ | MÉDIA | UMP antes de iniciar o AdMob (`monetization/AdsManager.kt:30-57`); "Opções de privacidade dos anúncios" nos Ajustes; mensagem "OneWord - GDPR" publicada no AdMob com "Não consentir" | — |
| 16 | Política de cookies | N/A | MÉDIA | App nativo, sem cookies próprios | — |
| 17 | Direitos dos titulares | ✅ | MÉDIA | Canal rogerinho.duraes@gmail.com, resposta em até 15 dias (política, §7) | — |
| 18 | Exclusão de dados | N/A | ALTA | Sem conta; apagar no app ou desinstalar remove os dados | — |
| 19 | Retenção de dados | ✅ | MÉDIA | Dados no aparelho até o usuário apagar; mensagens de contato até 12 meses após a resposta (política, §6) | — |
| 20 | Contratos com operadores | 👁 | MÉDIA | Operadores: Google (AdMob, UMP, Play Billing). Contas AdMob e Play ativas, com os termos do Google aceitos | Dono confirma no AdMob os termos de proteção de dados do Google |
| 21 | Termos de uso | ⚠️ | MÉDIA | Não há termos próprios; valem os da Google Play | Opcional: página curta de termos |
| 22 | Transparência de preços | ✅ | MÉDIA | Preço local vindo da Play no botão (`SettingsScreen.kt:122`); a Play mostra o total antes de pagar | — |
| 23 | Cobranças transparentes | ✅ | MÉDIA | Compra única, sem renovação; recibo enviado pela Google Play | — |
| 24 | Cancelamento de assinaturas | N/A | MÉDIA | Não há assinatura | — |
| 25 | Política de reembolso | ✅ | MÉDIA | Política diz que, em até 7 dias da compra, o reembolso pode ser pedido por e-mail (CDC art. 49): no Android o estorno é feito pelo Google Play; no iPhone, só a Apple estorna e o desenvolvedor ajuda no pedido (8e9e809 no PR #21, marcado [REVISAR COM JURÍDICO]) | — (no ar desde o merge do PR #21, 2026-12-06) |
| 26 | Identificação do fornecedor | ⚠️ | MÉDIA | Razão social, endereço e e-mail na política e na ficha da Play; sem CNPJ (decisão do dono); declaração de status de comerciante na Play pendente (prazo fev/2027) | Incluir CNPJ quando houver; declarar o status de comerciante |
| 27 | Publicidade transparente | ✅ | MÉDIA | Banner com rótulo "Anúncio"; ficha e Ajustes dizem onde há anúncios; "Contém anúncios" declarado na Play | — |
| 28 | Depoimentos autênticos | N/A | BAIXA | Não exibe depoimentos | — |
| 29 | Licenças de uso | ✅ | BAIXA | Diálogo "Licenças de código aberto" (`SettingsScreen.kt:148-166`) | — |
| 30 | Transparência sobre IA | N/A | MÉDIA | Sem IA no app; imagens da ficha geradas por código ("Não rotular recursos") | — |
| 31 | Backups automatizados | N/A | ALTA | Sem servidor nem banco central | — |
| 32 | Logs seguros | ✅ | MÉDIA | Nenhuma chamada a `Log.*` no código do app | — |
| 33 | Monitoramento de ameaças | ✅ | MÉDIA | Falhas e ANRs pelo Android vitals da Play Console | Acompanhar após o lançamento |
| 34 | Resposta a incidentes | 👁 | MÉDIA | Sem servidor; incidente provável seria em SDK de terceiro ou na chave de upload | Dono define quem age (ex.: pedir troca da chave de upload à Play) |
| 35 | Notificação de incidentes | 👁 | MÉDIA | A política (§9) promete avisar titulares e ANPD | Dono confirma o processo (prazo ANPD: 3 dias úteis) |
| 36 | Testes de segurança | ✅ | MÉDIA | `./gradlew :app:testDebugUnitTest :app:lintRelease`: 25/25 testes ok, lint sem erros (9 avisos: 3 do BouncyCastle, ver #10; demais de estilo/versão) | — |
| 37 | Revisão de código | ✅ | MÉDIA | Revisão independente da branch do Android (0 Critical, 3 Important corrigidos em 38207da); commits depois disso são só de documentação e material da loja | — |
| 38 | Privilégios administrativos | ✅ | ALTA | Chave de upload fora do repositório (`~/.oneword-keys`), senhas lidas de segredo (`app/build.gradle.kts:44-46`), `*.jks`/`keystore.properties` no `.gitignore`; nenhum arquivo de chave versionado | — |
| 39 | Gestão de vulnerabilidades | ⚠️ | MÉDIA | Sem rotina definida | Repetir a consulta OSV e o lint a cada release |
| 40 | Auditoria de conformidade | ✅ | BAIXA | Esta rodada | Revisar a cada release ou 6 meses |

Resumo: ✅ 22 · ⚠️ 3 · ❌ 0 · N/A 12 · 👁 3 — Bloqueios de publicação (❌ ALTA): nenhum. #11 e #25 resolvidos com o merge do PR #21. #10 resolvido em 2026-12-06 (BouncyCastle 1.87).

## Rodada 2026-12-06 · parcial (Android, redesenho visual)
Perfil: app Android (leitor RSVP), sem login, textos e histórico só no aparelho, compra única "Remover anúncios" pela Google Play, anúncios AdMob com consentimento UMP, sem IA, sem servidor próprio.

Escopo: só os itens tocados pelo PR do visual no estilo do iOS (Ajustes reescrito: compra, restauração, opções de privacidade, política, licenças). O comportamento não mudou, só a aparência. A rodada completa do Android antes da publicação continua na tarefa `android-compliance` do PLAN.md.

| # | Requisito | Status | Severidade | Evidência / motivo | Ação |
|---|-----------|--------|-----------|--------------------|------|
| 11 | Política de privacidade | ✅ | MÉDIA | Linha "Política de privacidade" segue nos Ajustes (`android/app/src/main/java/com/oneword/rsvp/ui/settings/SettingsScreen.kt:144`) | Conteúdo da política para o Android fica na rodada completa |
| 15 | Gestão de consentimento | ✅ | MÉDIA | "Opções de privacidade" aparece quando o UMP exige e abre o formulário (`SettingsScreen.kt:139-140`); revogar segue tão fácil quanto aceitar | — |
| 22 | Transparência de preços | ✅ | MÉDIA | O botão de compra mostra o preço local vindo da Play (`SettingsScreen.kt:122`); a Play mostra o total antes de pagar | — |
| 27 | Publicidade transparente | ✅ | MÉDIA | Banner AdMob com o rótulo "Anúncio" do próprio SDK; o rodapé dos Ajustes explica onde há anúncios e que nunca aparecem durante a leitura | — |
| 29 | Licenças de uso | ✅ | BAIXA | Diálogo "Licenças de código aberto" segue acessível (`SettingsScreen.kt:148-166`); ícones Material (Apache 2.0) | — |
| 37 | Revisão de código | ✅ | MÉDIA | Revisão independente da branch (0 Critical, 3 Important corrigidos em 38207da) | — |

Resumo (itens avaliados): ✅ 6 · ⚠️ 0 · ❌ 0 — Bloqueios de publicação: nenhum nesta rodada parcial.
