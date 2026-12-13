# Hortêncioflix 1.9.144

- Corrige uma falha do atualizador ao ler o manifesto em Android.
- Mantém a verificação do APK e da assinatura e introduz um novo endereço para o manifesto Stable.
- Se tens a versão 1.9.141 ou 1.9.143, instala o APK oficial por cima da versão atual para conservar os teus dados. A versão 1.9.135 mantém a atualização automática pelo protocolo legado.

- Android 1.9.144, versionCode 144, assinatura de produção.
- Roku 0.22.6, pacote para instalação manual.
- Canal stable. Commit `3207b8d6bd3bf28a0226aea93fdedd9ea311464e` no ramo `main`.
- CI de distribuição verificou Kotlin, testes de release, lint Android e a estrutura do ZIP Roku.
- APK e ZIP acompanhados de manifesto autenticado e SHA-256.
- Validação em dispositivos físicos e certificação Roku fora desta execução.
