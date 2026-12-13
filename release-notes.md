# Hortêncioflix 1.9.150

- A Pesquisa mantém os resultados disponíveis quando só parte das fontes responde.
- O Android cancela pedidos de reprodução de uma sessão anterior e apresenta diagnósticos sem os dados de acesso da origem.
- Nos Detalhes, podes repetir uma consulta que falhou sem sair do título. A aplicação distingue fontes indisponíveis, resposta incompleta e ausência de opções.

- Android 1.9.150, versionCode 150, assinatura de produção.
- Roku 0.22.6, pacote para instalação manual.
- Canal stable. Commit `47d7d3698728789a691c563d7f034ace8e81d36c` no ramo `main`.
- CI de distribuição verificou Kotlin, testes de release, lint Android e a estrutura do ZIP Roku.
- APK e ZIP acompanhados de manifesto autenticado e SHA-256.
- Validação em dispositivos físicos e certificação Roku fora desta execução.
