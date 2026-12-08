# Changelog — ARA 325

## 1.0.0 — 2026-12-08

Primeira versão do ARA 325, agente de equações diferenciais parciais em Java 17 puro, sem dependências externas.

- **Calor 1D** — esquema explícito FTCS (r ≤ 1/2), contornos Dirichlet e Neumann, condições iniciais gaussiana, seno e degrau.
- **Calor 2D** — esquema explícito em grade N×N (r ≤ 1/4), ponto quente no centro, mapa ASCII e SVG.
- **Onda 1D** — esquema leapfrog (CFL ≤ 1), contornos fixo (reflexão com inversão) e livre, modos pulso e seno.
- **Laplace 2D** — Jacobi, Gauss-Seidel e SOR (ω ótimo), topo sin(πx).
- **Poisson 2D** — fonte pontual no centro ou gaussiana, resolvido por SOR.
- **Soluções exatas** para validação: calor senoidal, onda senoidal e Laplace no centro (0,1993).
- **CLI** com `demo`, `calor`, `calor2d`, `onda`, `laplace`, `poisson` e `serve`; valores fora da faixa de estabilidade são recusados com mensagem em pt-BR.
- **Web** em `127.0.0.1:3250` (só JDK): página em pt-BR, JSON e SVG para as 4 EDPs, com 400/404/405.
- **Testes** com harness próprio: 71 verificações cobrindo os 4 fenômenos, estabilidade, energia, JSON/SVG e a web.
