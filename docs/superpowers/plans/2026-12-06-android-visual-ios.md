# Android com o visual do iPhone — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tema e as quatro telas do app Android com a cara do app iOS.

**Architecture:** Novo tema (cores iOS, tipografia de título grande) em `ui/theme/Theme.kt`; componentes visuais compartilhados em `ui/components/IosStyle.kt`; cada tela reescreve só a sua camada de UI. Única mudança de dados: a consulta da lista passa a trazer um trecho do texto. Um cálculo puro novo (`ReadingStats.lastDays`) alimenta o gráfico.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Room. Nenhuma dependência nova (gráfico em `Canvas`).

**Spec:** `docs/superpowers/specs/2026-12-06-android-visual-ios-design.md`

## Global Constraints

- Cores: destaque `#007AFF` (claro) / `#0A84FF` (escuro); fundo `#F2F2F7` com cartões `#FFFFFF`; escuro: fundo `#000000`, cartões `#1C1C1E`. `FocalRed` só na letra de foco.
- Selo de progresso azul; verde (`#34C759` / `#30D158`) quando terminado.
- Todo texto novo em `values/`, `values-pt/` e `values-es/`; nenhuma string literal na UI. Remover strings que deixarem de ser usadas (lint `UnusedResources`).
- Sem biblioteca nova; sem mudança de esquema do Room (versão 1 continua).
- Comportamento igual: importação, exclusão por toque longo, anúncios, compra, consentimento, leitura.

## Review Focus

- Modo escuro: todos os cartões e textos legíveis (sem cinza sobre preto). Conferir no emulador com `cmd uimode night yes`.
- Títulos e trechos longos (100+ caracteres, sem espaços) não quebram a linha da Biblioteca: `maxLines` + `Ellipsis`.
- Estatísticas sem nenhuma sessão: gráfico mostra 7 barras vazias e a lista de leituras mostra texto de vazio, sem divisão por zero (teste em `lastDays`).
- Sessão de um documento já excluído: "Últimas leituras" não quebra (some da lista).
- Versão de teste sem produto da Play: Ajustes mostra o texto de compra indisponível, não um botão desativado.

---

### Task 1: Tema, barra de abas e componentes compartilhados

**Files:**
- Modify: `android/app/src/main/java/com/oneword/rsvp/ui/theme/Theme.kt`
- Create: `android/app/src/main/java/com/oneword/rsvp/ui/components/IosStyle.kt`
- Modify: `android/app/src/main/java/com/oneword/rsvp/ui/NavHost.kt`

**Interfaces — Produces:**
- `val IosBlue: Color` (via `MaterialTheme.colorScheme.primary`), `val IosGreen: Color @Composable get()` (claro/escuro).
- `@Composable fun LargeTitle(text: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {})` — título 34sp negrito à esquerda, ações à direita, respeita a status bar.
- `@Composable fun GroupedSection(title: String?, modifier: Modifier = Modifier, footer: String? = null, content: @Composable ColumnScope.() -> Unit)` — título pequeno em caixa alta acima de um cartão branco de canto 12dp; rodapé opcional abaixo.
- `@Composable fun GroupedRow(icon: ImageVector?, iconTint: Color, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null)` — linha de 52dp com ícone em quadrado colorido de 28dp.
- `@Composable fun GroupedDivider()` — divisória recuada.
- `@Composable fun ThinProgress(progress: Float, color: Color, modifier: Modifier = Modifier)` — cápsula de 4dp.
- `@Composable fun Pill(text: String, color: Color)` — selo cápsula com fundo `color` a 12% e texto `color`.

- [ ] **Step 1:** Reescrever `Theme.kt`: `lightColorScheme`/`darkColorScheme` com as cores da Global Constraints (primary, background, surface, surfaceContainer*, surfaceVariant `#E5E5EA`/`#2C2C2E`, onSurfaceVariant `#8E8E93`, outlineVariant `#C6C6C8`/`#38383A`); manter `FocalRed`; expor `IosGreen`.
- [ ] **Step 2:** Criar `IosStyle.kt` com os componentes acima.
- [ ] **Step 3:** `NavHost.kt`: `NavigationBar(containerColor = surface)` com borda superior fina; `NavigationBarItem` com `indicatorColor = Transparent`, selecionado `primary`, não selecionado `onSurfaceVariant`.
- [ ] **Step 4:** `cd android && ./gradlew :app:compileDebugKotlin` → BUILD SUCCESSFUL.
- [ ] **Step 5:** Commit `feat(android): tema e componentes no estilo do iOS`.

### Task 2: Biblioteca

**Files:**
- Modify: `android/app/src/main/java/com/oneword/rsvp/data/Database.kt` (query `observeSummaries` + campo `DocumentSummary.snippet: String`)
- Modify: `android/app/src/main/java/com/oneword/rsvp/ui/library/LibraryScreen.kt`
- Modify: `android/app/src/main/res/values{,-pt,-es}/strings.xml`

**Interfaces — Consumes:** Task 1 (`LargeTitle`, `ThinProgress`, `Pill`, `IosGreen`).

- [ ] **Step 1:** Query: acrescentar `substr(text, 1, 160) AS snippet` à seleção; `DocumentSummary` ganha `val snippet: String`.
- [ ] **Step 2:** Topo com `LargeTitle(app_name)` e ação `+` (ícone `AddCircle`, cor primary) abrindo o mesmo menu de hoje; remover o FAB.
- [ ] **Step 3:** Lista em um cartão agrupado (estilo insetGrouped): cada linha = título (16sp semibold, 2 linhas) + trecho (14sp secundário, 2 linhas) + `Pill("N%")` à direita (verde se `currentIndex >= wordCount`) + `ThinProgress` + rodapé com ícone/“N palavras” à esquerda e ícone relógio/tempo restante à direita. Toque abre; toque longo pede exclusão (igual).
- [ ] **Step 4:** Estado vazio: ícone `Description` 64dp azul, título, texto e botão azul preenchido "Importar" (abre o menu) + botão de texto "Experimentar um texto de exemplo".
- [ ] **Step 5:** Strings novas (en/pt/es): `doc_words` ("%1$d words"/"%1$d palavras"/"%1$d palabras"), `doc_minutes_left` ("%1$d min left"/"%1$d min restantes"/"%1$d min restantes"), `doc_under_minute` ("Under 1 min"/"Menos de 1 min"/"Menos de 1 min"). Remover `doc_meta`.
- [ ] **Step 6:** `./gradlew :app:compileDebugKotlin` → OK. Commit `feat(android): Biblioteca no estilo do iOS`.

### Task 3: Estatísticas

**Files:**
- Modify: `android/app/src/main/java/com/oneword/rsvp/core/ReadingStats.kt`
- Test: `android/app/src/test/java/com/oneword/rsvp/core/CoreTest.kt`
- Modify: `android/app/src/main/java/com/oneword/rsvp/ui/stats/StatsScreen.kt`
- Modify: strings (3 idiomas)

**Interfaces — Produces:** `data class DayTotal(val date: LocalDate, val words: Int)`; `fun ReadingStats.lastDays(sessions: List<SessionRecord>, today: LocalDate, zone: ZoneId, days: Int = 7): List<DayTotal>` — exatamente `days` itens, do mais antigo a hoje, dias sem leitura com 0.

- [ ] **Step 1: Teste que falha**

```kotlin
@Test fun lastDaysFillsGapsOldestFirst() {
    val zone = ZoneId.of("UTC"); val today = LocalDate.of(2026, 12, 6)
    val s = listOf(
        SessionRecord(today.atStartOfDay(zone).toInstant().plusSeconds(60), 60.0, 100),
        SessionRecord(today.atStartOfDay(zone).toInstant().plusSeconds(120), 60.0, 50),
        SessionRecord(today.minusDays(2).atStartOfDay(zone).toInstant(), 60.0, 30),
        SessionRecord(today.minusDays(9).atStartOfDay(zone).toInstant(), 60.0, 999),
    )
    val days = ReadingStats.lastDays(s, today, zone)
    assertEquals(7, days.size)
    assertEquals(today.minusDays(6), days.first().date)
    assertEquals(listOf(0, 0, 0, 0, 30, 0, 150), days.map { it.words })
}
@Test fun lastDaysEmpty() {
    val days = ReadingStats.lastDays(emptyList(), LocalDate.of(2026, 12, 6), ZoneId.of("UTC"))
    assertEquals(7, days.size); assertTrue(days.all { it.words == 0 })
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*CoreTest*'` → FAIL (não compila: `lastDays`).
- [ ] **Step 3:** Implementar `lastDays`.
- [ ] **Step 4:** Rodar de novo → PASS.
- [ ] **Step 5:** Tela: `LargeTitle(tab_stats)`; cartão da sequência (ícone `LocalFireDepartment` laranja, "N dias", rótulo); cartão em degradê azul→índigo→roxo com "Tempo economizado", número grande branco (h/min) e nota `stat_saved_note`; cartão "Últimos 7 dias" com barras em `Canvas` (altura proporcional ao máximo; máximo 0 → barras mínimas cinza) e iniciais dos dias embaixo (`DayOfWeek.getDisplayName(TextStyle.NARROW, locale)`); grade 2×2 (palavras, velocidade média, tempo lendo, sessões); "Últimas leituras" (até 5 sessões, título do documento via `container.library.documents`, sessões sem documento omitidas; vazio → `stat_no_sessions`).
- [ ] **Step 6:** Strings novas: `stat_last_7_days`, `stat_recent`, `stat_no_sessions`, `session_meta` ("%1$d words · %2$d wpm"). 
- [ ] **Step 7:** Compilar + testes → OK. Commit `feat(android): Estatísticas no estilo do iOS`.

### Task 4: Ajustes

**Files:** Modify `ui/settings/SettingsScreen.kt`, strings (3 idiomas).

**Interfaces — Consumes:** `GroupedSection`, `GroupedRow`, `GroupedDivider`, `LargeTitle`.

- [ ] **Step 1:** `LargeTitle(tab_settings)`; seções agrupadas: Leitura (linha de velocidade com valor e slider fino; linha ORP com Switch), Anúncios (comprado → linha verde de agradecimento; pendente → texto; disponível → linha azul "Remover anúncios · preço"; indisponível → linha desativada + rodapé `purchase_unavailable`; linha "Restaurar compra"; rodapé `settings_ads_body`), Privacidade (opções de privacidade quando exigido, política, licenças; rodapé `settings_privacy_body`), Sobre (linha versão com valor à direita).
- [ ] **Step 2:** Strings novas: `purchase_unavailable` ("Purchases are only available when OneWord is installed from Google Play." / "A compra só fica disponível com o OneWord instalado pela Google Play." / "La compra solo está disponible con OneWord instalado desde Google Play."), `settings_about`, `settings_speed`, `version_label`.
- [ ] **Step 3:** Compilar → OK. Commit `feat(android): Ajustes em lista agrupada`.

### Task 5: Leitor

**Files:** Modify `ui/reader/ReaderScreen.kt`, strings (3 idiomas).

- [ ] **Step 1:** Fundo `background`; topo com voltar (seta) e título 17sp semibold centralizado, sem barra Material colorida.
- [ ] **Step 2:** Progresso: `ThinProgress` arrastável (toque/arraste chama `onSeek(fraction)`), texto "Palavra X de Y" e % alinhados.
- [ ] **Step 3:** Controles: frase anterior, −10, play/pause em círculo `primary` de 72dp, +10, próxima frase (ícones `onSurface`).
- [ ] **Step 4:** Velocidade: chip cápsula com `−` / "300 ppm" / `+` (passo 25, limites `RsvpConfig.MIN_WPM..MAX_WPM`), substitui o slider.
- [ ] **Step 5:** Strings novas: `wpm_short` ("%1$d wpm"/"%1$d ppm"/"%1$d ppm"), `slower`, `faster`. Remover `wpm_value` se ficar sem uso (Ajustes usa — manter).
- [ ] **Step 6:** Compilar → OK. Commit `feat(android): leitor com controles no estilo do iOS`.

### Task 6: Verificação

- [ ] **Step 1:** `cd android && ./gradlew clean testDebugUnitTest lintDebug assembleDebug :app:minifyReleaseWithR8` → BUILD SUCCESSFUL, 0 falhas.
- [ ] **Step 2:** Instalar no Pixel_10, conferir as quatro telas em português (`cmd locale` / `setprop persist.sys.locale pt-BR`) claro e escuro, Biblioteca vazia e cheia, Estatísticas sem sessão, Ajustes com compra indisponível.
- [ ] **Step 3:** PLAN.md: `android-look` → `[x]`. Commit `docs(plan): visual do Android no estilo do iOS`.
