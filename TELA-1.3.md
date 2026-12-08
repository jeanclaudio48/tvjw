# JW On Demand 1.3 — atualização visual

Base: ZIP estável 1.2. O JavaScript de automação, URL inicial, callbacks de reprodução, controles remotos, WebView e workflow do GitHub Actions não foram alterados. A única alteração funcional é a construção da camada visual de carregamento. O identificador Android foi mantido; versionCode 4, versionName 1.3.

A tela é desenhada por uma View Android nativa (Canvas), com proporção 16:9, três ondas animadas com curvas Bézier extraídas da prévia aprovada, transparências, bordas luminosas, luz ambiente, partículas e anel giratório. O título utiliza uma imagem local transparente, renderizada a partir dos vetores da prévia aprovada, sem arquivo de fonte ou download. Os textos secundários usam a fonte sans-serif do Android. Não há WebView adicional, GIF, vídeo ou dependência nova. Redesenho solicitado a cada 40 ms, apenas quando a camada está visível. A tela continua desaparecendo pelo mesmo callback de reprodução da 1.2, sem duração mínima.

Validação: executar `node tests/startup.test.js` para verificar a automação. O APK deve ser compilado pelo workflow original e testado na TV; fluidez e impacto de desempenho dependem do hardware.
