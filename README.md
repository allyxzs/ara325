# ARA 325 — Equações diferenciais parciais

![ARA 325](assets/logo.svg)

> **"O futuro de cada ponto depende dos vizinhos."**

[![Java 17](https://img.shields.io/badge/Java-17-007396?logo=openjdk)](https://openjdk.org/)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-green)](LICENSE)
[![CI](https://github.com/allyxzs/ara325/actions/workflows/ci.yml/badge.svg)](https://github.com/allyxzs/ara325/actions)

O **ARA 325** é um agente de **equações diferenciais parciais (EDPs)** em **Java 17 puro, sem nenhuma dependência externa**. Ele resolve as quatro EDPs clássicas da física pelo **método das diferenças finitas** — a ideia central é trocar cada derivada pelos valores dos vizinhos na grade — e valida tudo contra soluções exatas.

O ARA 322 cuidou das EDOs (uma variável). Agora chegou a hora das equações com espaço **e** tempo: o calor que se espalha, a onda que viaja, o equilíbrio que chega.

![Difusão do calor 2D](assets/demo.gif)

*O calor de um ponto quente se espalhando pela placa — 6 quadros da difusão.*

## As quatro equações

### 1. Calor — u_t = α·u_xx

Uma barra quente esfriando. O calor de cada ponto vaza para os vizinhos, e a temperatura se espalha como uma mancha que vai achatando.

O esquema explícito (FTCS) é:

```
u[i]^(n+1) = u[i]^n + r·(u[i+1]^n − 2u[i]^n + u[i−1]^n),   r = α·dt/dx²
```

**Estabilidade:** o esquema só funciona se **r ≤ 1/2**. Acima disso, a solução oscila e explode — e o ARA 325 **recusa** o valor em vez de mostrar um número errado:

```
$ java -jar ara325.jar calor --r 0.6
Erro: r = 0.6 fora da faixa estável. O esquema explícito do calor
exige r = α·dt/dx² ≤ 1/2; use r ≤ 0.5 (por exemplo, --r 0.4).
```

**Contornos:** Dirichlet (bordas fixas em 0, o calor escapa) e Neumann (bordas isoladas, fluxo zero — a energia total se conserva). **Condições iniciais:** pulso gaussiano, seno e degrau.

**Validação exata:** com u(x, 0) = sin(πx), α = 1 e bordas em 0, a solução exata é u(x, t) = sin(πx)·exp(−π²t). Em x = 0.5, t = 0.1:

| | valor |
|---|---|
| numérico (n=51, r=0.4, 625 passos) | 0.372538 |
| exato | 0.372708 |
| erro | 0.000170 |

### 2. Calor 2D — u_t = α·∇²u

A mesma ideia numa placa. Um ponto quente no centro, bordas frias em 0, e o calor se espalhando em todas as direções. Em 2D a estabilidade é mais rígida: **r ≤ 1/4**. Pelo princípio do máximo, a temperatura máxima só pode cair: com n=30 e r=0.2, o máximo vai de 1.0 a 0.001942 em 200 passos.

![Campo de Laplace](assets/heatmap.svg)

*Campo de Laplace com topo sin(πx): o calor do topo penetrando a placa.*

### 3. Onda — u_tt = c²·u_xx

Uma corda vibrando. O esquema leapfrog é:

```
u[i]^(n+1) = 2u[i]^n − u[i]^(n−1) + C²·(u[i+1]^n − 2u[i]^n + u[i−1]^n),   C = c·dt/dx
```

**Estabilidade (condição CFL):** a onda numérica não pode andar mais rápido que a onda física: **C ≤ 1**. Acima disso, a solução explode — e o ARA 325 recusa (`--cfl 1.1` devolve erro e sai com código 1).

**Contornos:** fixo (a corda presa reflete o pulso **com inversão** — o pico volta de cabeça para baixo) e livre (reflexão **sem** inversão). A energia da corda se conserva: no demo, vai de 4.932266 a 4.924664 em 20 passos.

**Validação exata:** com u(x, 0) = sin(πx) e velocidade inicial zero, u(0.5, t) = cos(πt):

| t | numérico | exato |
|---|---|---|
| 0.25 | 0.707107 | cos(π/4) = 0.707107 |
| 0.50 | 0.000000 | cos(π/2) = 0.000000 |

### 4. Laplace e Poisson — ∇²u = 0 e ∇²u = −s

O equilíbrio: quando nada mais muda no tempo, cada ponto vale a **média dos 4 vizinhos**. O ARA 325 resolve por iteração, até o resíduo máximo ficar menor que a tolerância:

| método | iterações (n=21, tol=1e-6) | centro |
|---|---|---|
| Jacobi | 668 | 0.199777 |
| Gauss-Seidel | 340 | 0.199779 |
| SOR (ω ótimo) | **47** | 0.199850 |

Os três métodos chegam ao mesmo centro (diferença < 1e-4), e o SOR é ~14× mais rápido que o Jacobi. O valor exato no centro é sinh(π/2)/sinh(π) ≈ **0.199268**.

Com uma fonte (Poisson), o campo ganha um pico no centro da fonte: fonte gaussiana, n=21 → máximo 0.016416 em (10, 10), em 32 iterações.

![Campo de Laplace](assets/print.png)

*Campo de Laplace 82×56: o topo quente penetrando a placa.*

## Tabela de estabilidade

| equação | esquema | condição de estabilidade |
|---|---|---|
| Calor 1D | FTCS explícito | r = α·dt/dx² ≤ 1/2 |
| Calor 2D | FTCS explícito | r = α·dt/dx² ≤ 1/4 |
| Onda 1D | leapfrog | C = c·dt/dx ≤ 1 (CFL) |
| Laplace/Poisson | Jacobi / Gauss-Seidel / SOR | converge para qualquer ω ∈ (0, 2); ω ótimo = 2/(1 + sin(π/(n−1))) |

## Uso

Pré-requisito: Java 17 ou superior. Não precisa instalar nada além do JDK.

```bash
make build          # compila e gera ara325.jar
java -jar ara325.jar demo
```

### CLI

```bash
java -jar ara325.jar --version
java -jar ara325.jar demo

# Calor 1D: seno, 625 passos, r = 0.4
java -jar ara325.jar calor --n 51 --passos 625 --r 0.4 --modo seno --contorno dirichlet

# Calor 1D com bordas isoladas (energia conservada)
java -jar ara325.jar calor --modo gaussiano --contorno neumann

# Calor 2D com mapa ASCII do campo
java -jar ara325.jar calor2d --n 30 --passos 200 --r 0.2

# Onda: pulso refletindo em contorno fixo
java -jar ara325.jar onda --n 51 --passos 45 --modo pulso --contorno fixo

# Laplace pelos três métodos
java -jar ara325.jar laplace --n 21 --metodo sor
java -jar ara325.jar laplace --n 21 --metodo jacobi

# Poisson com fonte gaussiana
java -jar ara325.jar poisson --n 21 --fonte gaussiana

# Servidor web em http://127.0.0.1:3250
java -jar ara325.jar serve [--port 3250]
```

Sem argumentos, o programa roda o `demo`. Opções desconhecidas, valores inválidos e parâmetros fora da faixa de estabilidade devolvem uma mensagem clara em pt-BR e saem com código diferente de zero.

### Servidor web

O servidor usa só o JDK (`com.sun.net.httpserver.HttpServer`), em `127.0.0.1:3250`.

| rota | o que devolve |
|---|---|
| `/` | página em pt-BR com as 4 EDPs e links para a API |
| `/api/calor?sinal=seno&n=50&passos=100&r=0.4` | JSON com o perfil final e a solução exata |
| `/api/calor.svg?sinal=gaussiano&n=50&passos=100` | SVG do perfil de temperatura |
| `/api/calor2d.svg?n=30&passos=200` | SVG do mapa de calor 2D |
| `/api/onda?modo=seno&n=50&passos=100` | JSON da corda, com energia |
| `/api/onda.svg?modo=pulso&n=50&passos=100` | SVG da corda |
| `/api/laplace?n=20&metodo=sor` | JSON com iterações, resíduo e centro |
| `/api/laplace.svg?n=20&metodo=sor` | SVG do campo de Laplace |
| `/api/poisson?fonte=centro` | JSON com iterações, resíduo e máximo |

Parâmetros ausentes ou inválidos devolvem **400**, rotas desconhecidas **404** e métodos diferentes de GET **405**.

Exemplo:

```bash
$ curl -s "http://127.0.0.1:3250/api/laplace?n=21&metodo=sor"
{"metodo":"sor","n":21,"iteracoes":47,"residuo":8.05983e-07,"centro":0.199850,"centroExato":0.199268}
```

## Estrutura do projeto

```
ara325/
├── README.md
├── LICENSE
├── CHANGELOG.md
├── Makefile
├── .gitignore
├── bin/
│   └── ara325                  # atalho: executa o jar
├── src/ara325/
│   ├── Main.java               # CLI, demo e servidor
│   ├── Heat1D.java             # calor 1D (FTCS, Dirichlet/Neumann)
│   ├── Heat2D.java             # calor 2D (FTCS, ponto quente)
│   ├── Wave1D.java             # onda 1D (leapfrog, fixo/livre)
│   ├── Laplace.java            # Laplace (Jacobi/GS/SOR)
│   ├── Poisson.java            # Poisson (SOR, fonte centro/gaussiana)
│   ├── Exact.java              # soluções exatas para validação
│   ├── Svg.java                # perfis e mapas de calor em SVG
│   ├── Json.java               # JSON à mão (sem dependências)
│   └── Web.java                # servidor HTTP (só JDK)
├── test/ara325/
│   └── Ara325Test.java         # harness próprio, 71 verificações
├── tools/
│   └── make_gifs.py            # gera demo.gif e print.png (PIL)
├── assets/
│   ├── logo.svg
│   ├── heatmap.svg
│   ├── demo.gif
│   └── print.png
└── .github/workflows/ci.yml
```

## Testes

O projeto usa um harness próprio (sem JUnit), no padrão da família ARA:

```bash
make test     # compila tudo e roda os 71 testes
make check    # test + build
```

Os 71 testes cobrem:

- **Calor 1D:** proximidade da solução exata (erro 0.000170 < 1e-3), forma do seno preservada, r=0.6 explodindo, r=0.6 recusado, r=0.5 estável, energia conservada com Neumann, bordas Dirichlet em 0.
- **Calor 2D:** máximo decaindo monotonicamente, centro esfriando, bordas em 0, r=0.3 recusado.
- **Onda:** seno em t=0.25 e t=0.5 contra o exato, reflexão invertida (fixo) e sem inversão (livre), CFL=1.1 explodindo, energia conservada.
- **Laplace:** resíduo < tol nos 3 métodos, centros concordando (< 1e-4), SOR mais rápido que Jacobi, centro ≈ 0.1993.
- **Poisson:** resíduo < tol, máximo no centro da fonte (pontual e gaussiana).
- **JSON/SVG:** chaves e tags esperadas nas saídas.
- **Web:** 200 nas rotas, 400 sem parâmetro obrigatório, 404 em rota desconhecida, 405 em POST, porta fechada após o stop.

Os testes web usam o `curl` para as requisições: em ambientes com sandbox de rede, as conexões TCP de processos Java para o loopback são interceptadas (o servidor funciona — o curl alcança todos os endpoints — mas o cliente HTTP do próprio Java recebe "Invalid Http response").

## Roadmap

- Calor 1D implícito (Crank–Nicolson), estável para qualquer r.
- Onda 2D (membrana vibrando) e modos normais.
- Calor com condutividade variável e fontes dependentes do tempo.
- Advecção-difusão (o calor que também é carregado pelo vento).
- Visualização animada da onda no navegador.

## Licença

MIT — veja [LICENSE](LICENSE). Feito por **allyxzs**.
