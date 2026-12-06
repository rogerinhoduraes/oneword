# Declarações do Play Console — rascunho para aprovação do dono

Nada aqui foi enviado. Cada resposta sai do código (`android/app`) ou do que o dono já decidiu.

| Seção | Resposta proposta | Base |
|---|---|---|
| Acesso ao app | Todo o app funciona sem login nem acesso especial | Não há conta |
| Anúncios | Sim, o app contém anúncios | Banner AdMob na Biblioteca e nas Estatísticas |
| Público-alvo | 13–15, 16–17 e 18+; **não** atrai crianças | Com menores de 13 entraria na política Famílias, que exige SDK de anúncio certificado e outras regras |
| Classificação (IARC) | Categoria "Referência, notícias ou educação". Violência, sexo, linguagem, drogas, apostas: não. Interação entre usuários: não. Compartilha localização: não. Compras digitais: **sim**. Acesso irrestrito à internet: **não** (o app só extrai o texto da página que o usuário pede; não é um navegador) | Mesmo critério do iPhone, que segue +4 |
| Segurança dos dados: coleta ou compartilha? | Sim, pelo SDK do AdMob | O app em si não envia nada a servidor próprio |
| Criptografia em trânsito | Sim | AdMob e Play usam HTTPS |
| Pedido de exclusão de dados | Não há conta; textos e histórico se apagam no app ou desinstalando | Sem servidor próprio |
| Tipos de dado (AdMob) | Localização aproximada; Interações com o app; Diagnóstico e falhas; IDs do dispositivo. Coletados, com finalidade Publicidade, Análise e Prevenção de fraude. Obrigatórios (o consentimento UMP só controla a personalização) | Orientação do Google para o AdMob |
| Tipos de dado (Play Billing) | Histórico de compras, coletado para Funcionalidade do app | Orientação do Google para o Play Billing (conferir o link de ajuda no formulário) |
| ID de publicidade | Sim, usado para publicidade | A permissão `AD_ID` entra pelo `play-services-ads` |
| App do governo / recursos financeiros / saúde / notícias | Não / nenhum / não / não | — |
| Categoria | Livros e referências | Ajustável: Educação ou Produtividade também servem |
| Contato | E-mail: **[pendente: dono informa]**; site: https://rogerinhoduraes.github.io/oneword/ | — |
| Política de privacidade | https://rogerinhoduraes.github.io/oneword/privacy.html, depois de ganhar a seção do Android | Item 11 da conformidade |
| Países | Os mesmos 174 do iPhone (todos menos a China) | Decisão do dono, 2026-12-06 |
