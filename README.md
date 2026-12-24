# AI INFINITY

Primeira versão Android do AI INFINITY.

## O que já está implementado
- Chat com seleção entre OpenAI, Claude e Gemini.
- Campo de chave de API separado para cada provedor.
- Histórico da conversa durante a sessão.
- Interface escura e adaptada a telas pequenas.
- Chaves armazenadas localmente no aparelho.

## Gerar o APK
O GitHub Actions compila um APK de depuração automaticamente quando há alterações na branch `main`.

1. Abra a aba **Actions**.
2. Selecione **Build AI INFINITY APK**.
3. Abra a execução mais recente e espere ficar verde.
4. Na seção **Artifacts**, baixe `AI-INFINITY-debug`.
5. Extraia o ZIP e instale o APK no Android.

## Importante
Esta é uma versão inicial. Ainda não inclui envio/edição de imagens nem sistema de plugins. Você precisa fornecer suas próprias chaves de API. O aplicativo não remove limites, cotas ou custos dos provedores. Para uso real, proteja suas chaves e não compartilhe o APK com elas salvas.
