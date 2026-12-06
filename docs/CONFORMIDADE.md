# Conformidade — OneWord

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
