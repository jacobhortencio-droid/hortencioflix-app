# Instruções para agentes de engenharia

## Escopo e autonomia
Trabalhar exclusivamente em `jacobhortencio-droid/hortencioflix-app`; não confundir com HJ-STREAMING-, Pushups-pro ou H-JPOS. Confirmar branch, HEAD, working tree, arquitetura e requisitos antes de modificar. Ler MASTER_ROADMAP.md e docs/HANDOVER.md. Preservar instruções locais mais específicas. Trabalhar autonomamente em alterações reversíveis autorizadas; não fazer force-push, apagar dados, trocar assinatura ou publicar releases sem validação e autorização aplicável.

## Método
Inspecionar código real; mapear tarefa HF e critérios; escolher solução madura, simples e segura; implementar em lotes coesos; testar; rever diff; corrigir; documentar e criar commit. Não duplicar seleção de fontes, filtros, sincronização, leitor, biblioteca ou atualizador existentes. Evitar migração total para Compose sem ADR e benchmark. Não adicionar dependências, serviços pagos ou recolha de dados sem análise de benefício, licença, custo e privacidade.

## Qualidade
Aplicar SOLID, DRY, KISS, separação de responsabilidades e tratamento de erros; timeouts, cancelamento, concorrência limitada, validação de entradas, logging redigido, ciclo de vida e recuperação. Segurança por desenho, menor privilégio, HTTPS, proteção de segredos e autorização. Só integrar conteúdos e APIs legalmente autorizados. Não contornar DRM, quotas ou limitações de fornecedores.

## Fluxo Git e CI
Utilizar branch de trabalho; confirmar alterações remotas antes de retomar sessão interrompida. Commits pequenos mas logicamente completos; evitar uma chamada/commit por ficheiro quando uma alteração é atómica. PR com IDs HF, testes e riscos. CI de validação sem secrets de release, sem deploy nem publicação. Não ignorar erros do compilador para obter verde. Não disparar workflow de produção inadvertidamente. Utilizar APK debug apenas em ambiente de teste; preservar applicationId e assinatura de release.

## Entregas
Atualizar MASTER_ROADMAP.md, ROADMAP.md (sem apagar histórico), ARCHITECTURE.md, SECURITY.md, CHANGELOG.md e documentação afetada. Distinguir análise, implementação, testes estáticos, mocks, emulador, dispositivo real e produção. Nunca declarar conclusão sem evidência. Se bloqueado, procurar alternativa segura e trabalhar em frentes independentes; documentar causa, tentativas e próximo passo.

## Design
Experiência premium original, cinematográfica, sem UI genérica; motion funcional, contraste, foco D-pad, estados de erro, reduced motion e layouts próprios mobile/tablet/TV. Não copiar assets sem licença. Revisar screenshots reais em cada resolução relevante.
