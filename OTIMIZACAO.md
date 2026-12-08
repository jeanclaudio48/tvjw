# JW On Demand 1.2 — acesso direto a Assistir agora

- Abre `https://www.jw.org/pt/biblioteca/videos/#pt/home` e aguarda exclusivamente o botão oficial Assistir agora, sem clicar em categorias ou vídeos individuais.
- O primeiro clique não tem espera artificial. O observador do DOM e o fallback de 250 ms durante o carregamento continuam ativos.
- Evita cliques repetidos enquanto o player inicializa (janela de 15 s antes de nova tentativa).
- Mantém a sequência de reprodução do próprio site, tela de carregamento, resolução padrão, tela cheia, controle remoto e recuperação após erros. O reinício retorna à página inicial de vídeos.
- Injeção antecipada via AndroidX WebKit 1.9.0 em WebViews compatíveis, com fallback original. Pré-carregamento auto sem chamar load() nem alterar resolução. Evita play() concorrentes.

## Diagnóstico
Com depuração ADB habilitada e conectada à TV, execute `adb logcat -s JWOnDemand:I`. Os registros incluem início de página, assistir, fonte, pedido de reprodução, metadados, canplay, playing e buffering. Não incluem URLs dos vídeos nem dados pessoais.

## Teste
`node tests/startup.test.js` simula a página inicial, aparecimento tardio do botão, proteção contra cliques duplicados, reprodução e retorno à página principal. Não substitui testes reais de WebView. A compilação Android deve ser realizada pelo GitHub Actions existente. A velocidade de rede, resposta do site e desempenho da TV não foram medidos.
